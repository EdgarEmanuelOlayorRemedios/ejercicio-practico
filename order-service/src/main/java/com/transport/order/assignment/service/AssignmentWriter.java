package com.transport.order.assignment.service;

import com.transport.order.assignment.exception.AssignmentAlreadyExistsException;
import com.transport.order.assignment.exception.OrderNotAssignableException;
import com.transport.order.assignment.model.Assignment;
import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.model.Order;
import com.transport.order.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class AssignmentWriter {

    private final OrderRepository orderRepository;
    private final AssignmentRepository assignmentRepository;
    private final Clock clock;

    public AssignmentWriter(
            OrderRepository orderRepository,
            AssignmentRepository assignmentRepository,
            Clock clock
    ) {
        this.orderRepository = orderRepository;
        this.assignmentRepository = assignmentRepository;
        this.clock = clock;
    }

    @Transactional
    public Assignment assign(UUID orderId, UUID driverId) {

        Order order = orderRepository.findWithLockById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        if (!order.isAssignable()) {
            throw new OrderNotAssignableException(orderId);
        }

        if (assignmentRepository.existsByOrderId(orderId)) {
            throw new AssignmentAlreadyExistsException(orderId);
        }

        return assignmentRepository.save(
                Assignment.create(orderId, driverId, Instant.now(clock))
        );
    }
}
