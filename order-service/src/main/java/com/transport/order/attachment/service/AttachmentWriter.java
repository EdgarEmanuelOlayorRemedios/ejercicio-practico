package com.transport.order.attachment.service;

import com.transport.order.assignment.model.Assignment;
import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.attachment.exception.OrderCancelledException;
import com.transport.order.attachment.exception.UnknownAssignmentException;
import com.transport.order.attachment.model.Attachment;
import com.transport.order.attachment.repository.AttachmentRepository;
import com.transport.order.attachment.validation.ValidatedFile;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.model.Order;
import com.transport.order.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class AttachmentWriter {

    private final OrderRepository orderRepository;
    private final AssignmentRepository assignmentRepository;
    private final AttachmentRepository attachmentRepository;
    private final Clock clock;

    public AttachmentWriter(
            OrderRepository orderRepository,
            AssignmentRepository assignmentRepository,
            AttachmentRepository attachmentRepository,
            Clock clock
    ) {
        this.orderRepository = orderRepository;
        this.assignmentRepository = assignmentRepository;
        this.attachmentRepository = attachmentRepository;
        this.clock = clock;
    }

    @Transactional
    public Attachment save(UUID assignmentId, ValidatedFile file, String storageKey) {

        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new UnknownAssignmentException(assignmentId));

        Order order = orderRepository.findWithLockById(assignment.getOrderId())
                .orElseThrow(() -> new OrderNotFoundException(assignment.getOrderId()));

        if (!order.acceptsAttachments()) {
            throw new OrderCancelledException(assignment.getOrderId());
        }

        return attachmentRepository.save(Attachment.create(
                assignmentId,
                file.type(),
                file.originalName(),
                storageKey,
                file.contentType(),
                file.size(),
                Instant.now(clock)
        ));
    }
}
