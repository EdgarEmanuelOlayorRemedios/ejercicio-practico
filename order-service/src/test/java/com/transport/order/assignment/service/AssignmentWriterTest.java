package com.transport.order.assignment.service;

import com.transport.order.assignment.exception.AssignmentAlreadyExistsException;
import com.transport.order.assignment.exception.OrderNotAssignableException;
import com.transport.order.assignment.model.Assignment;
import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.model.Order;
import com.transport.order.order.model.OrderStatus;
import com.transport.order.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssignmentWriterTest {

    private static final Instant NOW = Instant.parse("2026-12-10T11:00:00Z");

    private final UUID orderId = UUID.randomUUID();
    private final UUID driverId = UUID.randomUUID();

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    private AssignmentWriter assignmentWriter;

    @BeforeEach
    void setUp() {
        assignmentWriter = new AssignmentWriter(
                orderRepository,
                assignmentRepository,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void shouldSaveAssignmentForLockedCreatedOrder() {

        givenLockedOrder(createOrder());
        when(assignmentRepository.save(any(Assignment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Assignment assignment = assignmentWriter.assign(orderId, driverId);

        assertEquals(orderId, assignment.getOrderId());
        assertEquals(driverId, assignment.getDriverId());
        assertEquals(NOW, assignment.getAssignedAt());
    }

    @Test
    void shouldRejectOrderRemovedBeforeLock() {

        when(orderRepository.findWithLockById(orderId)).thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> assignmentWriter.assign(orderId, driverId)
        );

        verifyNoInteractions(assignmentRepository);
    }

    @Test
    void shouldRejectOrderThatChangedStatusBeforeLock() {

        Order order = createOrder();
        order.changeStatus(OrderStatus.CANCELLED, false, NOW);
        givenLockedOrder(order);

        assertThrows(
                OrderNotAssignableException.class,
                () -> assignmentWriter.assign(orderId, driverId)
        );

        verifyNoInteractions(assignmentRepository);
    }

    @Test
    void shouldRejectSecondAssignment() {

        givenLockedOrder(createOrder());
        when(assignmentRepository.existsByOrderId(orderId)).thenReturn(true);

        assertThrows(
                AssignmentAlreadyExistsException.class,
                () -> assignmentWriter.assign(orderId, driverId)
        );

        verify(assignmentRepository, never()).save(any());
    }

    private void givenLockedOrder(Order order) {
        when(orderRepository.findWithLockById(orderId)).thenReturn(Optional.of(order));
    }

    private Order createOrder() {
        return Order.create("Ciudad de México", "Puebla", NOW);
    }
}
