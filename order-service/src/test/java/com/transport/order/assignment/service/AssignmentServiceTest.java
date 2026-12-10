package com.transport.order.assignment.service;

import com.transport.order.assignment.dto.AssignmentDetailsResponse;
import com.transport.order.assignment.dto.AssignmentResponse;
import com.transport.order.assignment.dto.CreateAssignmentRequest;
import com.transport.order.assignment.exception.AssignmentAlreadyExistsException;
import com.transport.order.assignment.exception.AssignmentNotFoundException;
import com.transport.order.assignment.exception.DriverInactiveException;
import com.transport.order.assignment.exception.DriverNotFoundException;
import com.transport.order.assignment.exception.OrderNotAssignableException;
import com.transport.order.assignment.mapper.AssignmentMapper;
import com.transport.order.assignment.model.Assignment;
import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.attachment.mapper.AttachmentMapper;
import com.transport.order.attachment.model.Attachment;
import com.transport.order.attachment.model.AttachmentType;
import com.transport.order.attachment.repository.AttachmentRepository;
import com.transport.order.client.DriverServiceClient;
import com.transport.order.client.dto.DriverResponse;
import com.transport.order.client.exception.DriverServiceUnavailableException;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.model.Order;
import com.transport.order.order.model.OrderStatus;
import com.transport.order.order.repository.OrderRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-10T11:00:00Z");

    private final UUID orderId = UUID.randomUUID();
    private final UUID driverId = UUID.randomUUID();

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private AssignmentWriter assignmentWriter;

    @Mock
    private DriverServiceClient driverServiceClient;

    @Mock
    private AttachmentRepository attachmentRepository;

    private AssignmentService assignmentService;

    @BeforeEach
    void setUp() {
        assignmentService = new AssignmentService(
                orderRepository,
                assignmentRepository,
                assignmentWriter,
                driverServiceClient,
                Mappers.getMapper(AssignmentMapper.class),
                attachmentRepository,
                Mappers.getMapper(AttachmentMapper.class)
        );
    }

    @Test
    void shouldAssignActiveDriver() {

        givenOrder(createOrder());
        givenDriver(true);
        when(assignmentWriter.assign(orderId, driverId))
                .thenReturn(Assignment.create(orderId, driverId, NOW));

        AssignmentResponse response = assign();

        assertEquals(orderId, response.orderId());
        assertEquals(driverId, response.driverId());
        assertEquals(NOW, response.assignedAt());
    }

    @Test
    void shouldRejectUnknownOrderWithoutCallingDriverService() {

        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, this::assign);

        verifyNoInteractions(driverServiceClient, assignmentWriter);
    }

    @Test
    void shouldRejectCancelledOrderWithoutCallingDriverService() {

        Order order = createOrder();
        order.changeStatus(OrderStatus.CANCELLED, false, NOW);
        givenOrder(order);

        assertThrows(OrderNotAssignableException.class, this::assign);

        verifyNoInteractions(driverServiceClient, assignmentWriter);
    }

    @Test
    void shouldRejectUnknownDriver() {

        givenOrder(createOrder());
        when(driverServiceClient.findById(driverId)).thenReturn(Optional.empty());

        assertThrows(DriverNotFoundException.class, this::assign);

        verifyNoInteractions(assignmentWriter);
    }

    @Test
    void shouldRejectInactiveDriver() {

        givenOrder(createOrder());
        givenDriver(false);

        assertThrows(DriverInactiveException.class, this::assign);

        verifyNoInteractions(assignmentWriter);
    }

    @Test
    void shouldNotPersistWhenDriverServiceFails() {

        givenOrder(createOrder());
        when(driverServiceClient.findById(driverId))
                .thenThrow(new DriverServiceUnavailableException());

        assertThrows(DriverServiceUnavailableException.class, this::assign);

        verifyNoInteractions(assignmentWriter);
    }

    @Test
    void shouldTranslateUniqueConstraintViolation() {

        givenOrder(createOrder());
        givenDriver(true);
        when(assignmentWriter.assign(orderId, driverId))
                .thenThrow(integrityViolation("uk_assignments_order_id"));

        assertThrows(AssignmentAlreadyExistsException.class, this::assign);
    }

    @Test
    void shouldPropagateOtherIntegrityViolations() {

        givenOrder(createOrder());
        givenDriver(true);
        DataIntegrityViolationException violation =
                integrityViolation("fk_assignments_order");
        when(assignmentWriter.assign(orderId, driverId)).thenThrow(violation);

        assertSame(violation, assertThrows(DataIntegrityViolationException.class, this::assign));
    }

    @Test
    void shouldFindAssignmentOfOrder() {

        givenOrder(createOrder());
        when(assignmentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(Assignment.create(orderId, driverId, NOW)));

        when(attachmentRepository.findByAssignmentIdOrderByCreatedAtAscIdAsc(any()))
                .thenReturn(List.of(Attachment.create(
                        UUID.randomUUID(), AttachmentType.DOCUMENT, "guia.pdf",
                        "key.pdf", "application/pdf", 8, NOW
                )));

        AssignmentDetailsResponse response = assignmentService.findByOrderId(orderId);

        assertEquals(driverId, response.driverId());
        assertEquals("guia.pdf", response.attachments().getFirst().originalName());
    }

    @Test
    void shouldRejectOrderWithoutAssignment() {

        givenOrder(createOrder());
        when(assignmentRepository.findByOrderId(orderId)).thenReturn(Optional.empty());

        assertThrows(
                AssignmentNotFoundException.class,
                () -> assignmentService.findByOrderId(orderId)
        );
    }

    private AssignmentResponse assign() {
        return assignmentService.assign(orderId, new CreateAssignmentRequest(driverId));
    }

    private void givenOrder(Order order) {
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
    }

    private void givenDriver(boolean active) {
        when(driverServiceClient.findById(driverId)).thenReturn(Optional.of(
                new DriverResponse(driverId, "Juan Pérez", "LIC-2026-0001", active)
        ));
    }

    private Order createOrder() {
        return Order.create("Ciudad de México", "Puebla", NOW);
    }

    private DataIntegrityViolationException integrityViolation(String constraint) {
        return new DataIntegrityViolationException(
                "violation",
                new ConstraintViolationException("violation", new SQLException(), constraint)
        );
    }
}
