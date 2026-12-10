package com.transport.order.assignment.dto;

import com.transport.order.attachment.dto.AttachmentResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssignmentDetailsResponse(
        UUID id,
        UUID orderId,
        UUID driverId,
        Instant assignedAt,
        List<AttachmentResponse> attachments
) {
}
