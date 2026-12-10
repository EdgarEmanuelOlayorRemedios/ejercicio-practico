package com.transport.order.attachment.service;

import com.transport.order.assignment.model.Assignment;
import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.attachment.exception.OrderCancelledException;
import com.transport.order.attachment.model.Attachment;
import com.transport.order.attachment.model.AttachmentType;
import com.transport.order.attachment.repository.AttachmentRepository;
import com.transport.order.attachment.validation.ValidatedFile;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttachmentWriterTest {

    private static final Instant NOW = Instant.parse("2026-12-10T11:00:00Z");

    private final UUID assignmentId = UUID.randomUUID();
    private final UUID orderId = UUID.randomUUID();
    private final ValidatedFile file = new ValidatedFile(
            AttachmentType.IMAGE, "image/png", "png", "foto.png", 10
    );

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private AttachmentRepository attachmentRepository;

    private AttachmentWriter attachmentWriter;

    @BeforeEach
    void setUp() {
        attachmentWriter = new AttachmentWriter(
                orderRepository,
                assignmentRepository,
                attachmentRepository,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void shouldSaveMetadataUnderOrderLock() {

        givenLockedOrder(createOrder());
        when(attachmentRepository.save(any(Attachment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Attachment attachment = attachmentWriter.save(assignmentId, file, "key.png");

        assertEquals("key.png", attachment.getStorageKey());
        assertEquals("image/png", attachment.getContentType());
        assertEquals(NOW, attachment.getCreatedAt());
    }

    @Test
    void shouldRejectOrderCancelledBeforeLock() {

        Order order = createOrder();
        order.changeStatus(OrderStatus.CANCELLED, false, NOW);
        givenLockedOrder(order);

        assertThrows(
                OrderCancelledException.class,
                () -> attachmentWriter.save(assignmentId, file, "key.png")
        );

        verifyNoInteractions(attachmentRepository);
    }

    private void givenLockedOrder(Order order) {
        when(assignmentRepository.findById(assignmentId))
                .thenReturn(Optional.of(Assignment.create(orderId, UUID.randomUUID(), NOW)));
        when(orderRepository.findWithLockById(orderId)).thenReturn(Optional.of(order));
    }

    private Order createOrder() {
        return Order.create("Ciudad de México", "Puebla", NOW);
    }
}
