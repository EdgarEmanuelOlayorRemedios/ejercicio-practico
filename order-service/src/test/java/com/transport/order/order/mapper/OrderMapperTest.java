package com.transport.order.order.mapper;

import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.model.Order;
import com.transport.order.order.model.OrderStatus;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderMapperTest {

    private final OrderMapper mapper = Mappers.getMapper(OrderMapper.class);

    @Test
    void shouldMapAllOrderFields() {

        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-12-10T10:00:00Z");
        Instant updatedAt = Instant.parse("2026-12-10T11:00:00Z");

        Order order = Order.create("Ciudad de México", "Puebla", createdAt);
        order.changeStatus(OrderStatus.CANCELLED, false, updatedAt);
        ReflectionTestUtils.setField(order, "id", id);

        OrderResponse response = mapper.toResponse(order);

        assertEquals(
                new OrderResponse(
                        id,
                        OrderStatus.CANCELLED,
                        "Ciudad de México",
                        "Puebla",
                        createdAt,
                        updatedAt
                ),
                response
        );
    }
}
