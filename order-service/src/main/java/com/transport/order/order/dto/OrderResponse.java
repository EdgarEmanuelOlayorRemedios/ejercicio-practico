package com.transport.order.order.dto;

import com.transport.order.order.model.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        OrderStatus status,
        String origin,
        String destination,
        Instant createdAt,
        Instant updatedAt
) {
}
