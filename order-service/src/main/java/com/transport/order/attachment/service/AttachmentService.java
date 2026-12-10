package com.transport.order.attachment.service;

import com.transport.order.assignment.model.Assignment;
import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.attachment.dto.AttachmentResponse;
import com.transport.order.attachment.exception.OrderCancelledException;
import com.transport.order.attachment.exception.UnknownAssignmentException;
import com.transport.order.attachment.mapper.AttachmentMapper;
import com.transport.order.attachment.model.Attachment;
import com.transport.order.attachment.repository.AttachmentRepository;
import com.transport.order.attachment.validation.FileValidator;
import com.transport.order.attachment.validation.ValidatedFile;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.model.Order;
import com.transport.order.order.repository.OrderRepository;
import com.transport.order.storage.FileStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;

@Service
public class AttachmentService {

    private static final Logger log = LoggerFactory.getLogger(AttachmentService.class);

    private final OrderRepository orderRepository;
    private final AssignmentRepository assignmentRepository;
    private final AttachmentRepository attachmentRepository;
    private final AttachmentWriter attachmentWriter;
    private final FileValidator fileValidator;
    private final FileStorage fileStorage;
    private final AttachmentMapper attachmentMapper;

    public AttachmentService(
            OrderRepository orderRepository,
            AssignmentRepository assignmentRepository,
            AttachmentRepository attachmentRepository,
            AttachmentWriter attachmentWriter,
            FileValidator fileValidator,
            FileStorage fileStorage,
            AttachmentMapper attachmentMapper
    ) {
        this.orderRepository = orderRepository;
        this.assignmentRepository = assignmentRepository;
        this.attachmentRepository = attachmentRepository;
        this.attachmentWriter = attachmentWriter;
        this.fileValidator = fileValidator;
        this.fileStorage = fileStorage;
        this.attachmentMapper = attachmentMapper;
    }

    public AttachmentResponse upload(UUID assignmentId, MultipartFile file) {

        ValidatedFile validated = fileValidator.validate(file);
        ensureAcceptsAttachments(findAssignment(assignmentId));

        String storageKey = UUID.randomUUID() + "." + validated.extension();
        store(file, storageKey);

        Attachment attachment;
        try {
            attachment = attachmentWriter.save(assignmentId, validated, storageKey);
        } catch (RuntimeException exception) {
            discard(storageKey, exception);
            throw exception;
        }

        return attachmentMapper.toResponse(attachment);
    }

    public List<AttachmentResponse> findByAssignmentId(UUID assignmentId) {

        findAssignment(assignmentId);

        return attachmentRepository.findByAssignmentIdOrderByCreatedAtAscIdAsc(assignmentId)
                .stream()
                .map(attachmentMapper::toResponse)
                .toList();
    }

    private Assignment findAssignment(UUID assignmentId) {
        return assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new UnknownAssignmentException(assignmentId));
    }

    private void ensureAcceptsAttachments(Assignment assignment) {
        Order order = orderRepository.findById(assignment.getOrderId())
                .orElseThrow(() -> new OrderNotFoundException(assignment.getOrderId()));

        if (!order.acceptsAttachments()) {
            throw new OrderCancelledException(assignment.getOrderId());
        }
    }

    private void store(MultipartFile file, String storageKey) {
        try (InputStream content = file.getInputStream()) {
            fileStorage.store(content, storageKey);
        } catch (IOException exception) {
            throw new UncheckedIOException("No se pudo leer el archivo", exception);
        }
    }

    private void discard(String storageKey, RuntimeException cause) {
        try {
            fileStorage.delete(storageKey);
        } catch (RuntimeException deletionFailure) {
            cause.addSuppressed(deletionFailure);
            log.atError()
                    .addKeyValue("event", "attachment.compensation.failed")
                    .addKeyValue("storageKey", storageKey)
                    .setCause(deletionFailure)
                    .log("No se pudo eliminar un archivo sin metadatos");
        }
    }
}
