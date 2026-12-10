package com.transport.order.order.dto;

import com.transport.order.order.model.OrderStatus;

import java.time.Instant;

public record OrderFilter(
        OrderStatus status,
        String origin,
        String destination,
        Instant createdFrom,
        Instant createdTo
) {
}
