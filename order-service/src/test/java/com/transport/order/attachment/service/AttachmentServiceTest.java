package com.transport.order.attachment.service;

import com.transport.order.assignment.model.Assignment;
import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.attachment.dto.AttachmentResponse;
import com.transport.order.attachment.exception.OrderCancelledException;
import com.transport.order.attachment.exception.UnknownAssignmentException;
import com.transport.order.attachment.exception.UnsupportedFileTypeException;
import com.transport.order.attachment.mapper.AttachmentMapper;
import com.transport.order.attachment.model.Attachment;
import com.transport.order.attachment.model.AttachmentType;
import com.transport.order.attachment.repository.AttachmentRepository;
import com.transport.order.attachment.validation.FileValidator;
import com.transport.order.attachment.validation.ValidatedFile;
import com.transport.order.order.model.Order;
import com.transport.order.order.model.OrderStatus;
import com.transport.order.order.repository.OrderRepository;
import com.transport.order.storage.FileStorage;
import com.transport.order.storage.FileStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-10T11:00:00Z");

    private final UUID assignmentId = UUID.randomUUID();
    private final UUID orderId = UUID.randomUUID();
    private final MockMultipartFile pdf = new MockMultipartFile(
            "file", "guia.pdf", "text/plain", "%PDF-1.7".getBytes()
    );

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private AttachmentRepository attachmentRepository;

    @Mock
    private AttachmentWriter attachmentWriter;

    @Mock
    private FileStorage fileStorage;

    private AttachmentService attachmentService;

    @BeforeEach
    void setUp() {
        attachmentService = new AttachmentService(
                orderRepository,
                assignmentRepository,
                attachmentRepository,
                attachmentWriter,
                new FileValidator(),
                fileStorage,
                Mappers.getMapper(AttachmentMapper.class)
        );
    }

    @Test
    void shouldStoreFileAndRegisterMetadataUnderSameKey() throws Exception {

        givenAssignment(createOrder());
        when(attachmentWriter.save(eq(assignmentId), any(ValidatedFile.class), any()))
                .thenReturn(attachment());

        AttachmentResponse response = attachmentService.upload(assignmentId, pdf);

        ArgumentCaptor<String> storedKey = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<InputStream> content = ArgumentCaptor.forClass(InputStream.class);
        verify(fileStorage).store(content.capture(), storedKey.capture());
        verify(attachmentWriter).save(eq(assignmentId), any(ValidatedFile.class), eq(storedKey.getValue()));
        verify(fileStorage, never()).delete(any());
        assertTrue(storedKey.getValue().endsWith(".pdf"));
        assertEquals(AttachmentType.DOCUMENT, response.type());
    }

    @Test
    void shouldNotWriteInvalidFile() {

        MockMultipartFile invalid = new MockMultipartFile("file", "a.pdf", "application/pdf", "MZ".getBytes());

        assertThrows(UnsupportedFileTypeException.class, () -> attachmentService.upload(assignmentId, invalid));

        verifyNoInteractions(fileStorage, attachmentWriter);
    }

    @Test
    void shouldNotWriteWhenAssignmentDoesNotExist() {

        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.empty());

        assertThrows(UnknownAssignmentException.class, () -> attachmentService.upload(assignmentId, pdf));

        verifyNoInteractions(fileStorage, attachmentWriter);
    }

    @Test
    void shouldNotWriteWhenOrderIsCancelled() {

        Order order = createOrder();
        order.changeStatus(OrderStatus.CANCELLED, false, NOW);
        givenAssignment(order);

        assertThrows(OrderCancelledException.class, () -> attachmentService.upload(assignmentId, pdf));

        verifyNoInteractions(fileStorage, attachmentWriter);
    }

    @Test
    void shouldDeleteFileWhenMetadataCannotBeSaved() {

        givenAssignment(createOrder());
        RuntimeException failure = new IllegalStateException("commit");
        when(attachmentWriter.save(eq(assignmentId), any(), any())).thenThrow(failure);

        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> attachmentService.upload(assignmentId, pdf)));

        ArgumentCaptor<String> storageKey = ArgumentCaptor.forClass(String.class);
        verify(fileStorage).store(any(), storageKey.capture());
        verify(fileStorage).delete(storageKey.getValue());
    }

    @Test
    void shouldKeepOriginalErrorWhenCompensationFails() {

        givenAssignment(createOrder());
        RuntimeException failure = new IllegalStateException("commit");
        FileStorageException deletionFailure = new FileStorageException("delete", new RuntimeException());
        when(attachmentWriter.save(eq(assignmentId), any(), any())).thenThrow(failure);
        doThrow(deletionFailure).when(fileStorage).delete(any());

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> attachmentService.upload(assignmentId, pdf));

        assertSame(failure, thrown);
        assertArrayEquals(new Throwable[]{deletionFailure}, thrown.getSuppressed());
    }

    @Test
    void shouldListAttachmentsOfAssignment() {

        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment()));
        when(attachmentRepository.findByAssignmentIdOrderByCreatedAtAscIdAsc(assignmentId))
                .thenReturn(List.of(attachment()));

        assertEquals(1, attachmentService.findByAssignmentId(assignmentId).size());
    }

    private void givenAssignment(Order order) {
        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment()));
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
    }

    private Assignment assignment() {
        return Assignment.create(orderId, UUID.randomUUID(), NOW);
    }

    private Attachment attachment() {
        return Attachment.create(
                assignmentId, AttachmentType.DOCUMENT, "guia.pdf", "key.pdf", "application/pdf", 8, NOW
        );
    }

    private Order createOrder() {
        return Order.create("Ciudad de México", "Puebla", NOW);
    }
}
