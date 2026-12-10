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
import com.transport.order.attachment.repository.AttachmentRepository;
import com.transport.order.client.DriverServiceClient;
import com.transport.order.client.dto.DriverResponse;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.model.Order;
import com.transport.order.order.repository.OrderRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AssignmentService {

    private static final String UNIQUE_ORDER_CONSTRAINT = "uk_assignments_order_id";

    private final OrderRepository orderRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentWriter assignmentWriter;
    private final DriverServiceClient driverServiceClient;
    private final AssignmentMapper assignmentMapper;
    private final AttachmentRepository attachmentRepository;
    private final AttachmentMapper attachmentMapper;

    public AssignmentService(
            OrderRepository orderRepository,
            AssignmentRepository assignmentRepository,
            AssignmentWriter assignmentWriter,
            DriverServiceClient driverServiceClient,
            AssignmentMapper assignmentMapper,
            AttachmentRepository attachmentRepository,
            AttachmentMapper attachmentMapper
    ) {
        this.orderRepository = orderRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentWriter = assignmentWriter;
        this.driverServiceClient = driverServiceClient;
        this.assignmentMapper = assignmentMapper;
        this.attachmentRepository = attachmentRepository;
        this.attachmentMapper = attachmentMapper;
    }

    public AssignmentResponse assign(UUID orderId, CreateAssignmentRequest request) {

        Order order = findOrder(orderId);

        if (!order.isAssignable()) {
            throw new OrderNotAssignableException(orderId);
        }

        UUID driverId = request.driverId();
        DriverResponse driver = driverServiceClient.findById(driverId)
                .orElseThrow(() -> new DriverNotFoundException(driverId));

        if (!driver.active()) {
            throw new DriverInactiveException(driverId);
        }

        try {
            return assignmentMapper.toResponse(
                    assignmentWriter.assign(orderId, driverId)
            );
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateAssignment(exception)) {
                throw new AssignmentAlreadyExistsException(orderId);
            }
            throw exception;
        }
    }

    public AssignmentDetailsResponse findByOrderId(UUID orderId) {

        findOrder(orderId);

        Assignment assignment = assignmentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new AssignmentNotFoundException(orderId));

        return new AssignmentDetailsResponse(
                assignment.getId(),
                assignment.getOrderId(),
                assignment.getDriverId(),
                assignment.getAssignedAt(),
                attachmentRepository.findByAssignmentIdOrderByCreatedAtAscIdAsc(assignment.getId())
                        .stream()
                        .map(attachmentMapper::toResponse)
                        .toList()
        );
    }

    private Order findOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private boolean isDuplicateAssignment(DataIntegrityViolationException exception) {
        return exception.getCause() instanceof ConstraintViolationException violation
                && UNIQUE_ORDER_CONSTRAINT.equalsIgnoreCase(violation.getConstraintName());
    }
}
