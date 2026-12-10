package com.transport.order.order.model;

import com.transport.order.order.exception.InvalidOrderTransitionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {

    private static final Instant CREATED_AT =
            Instant.parse("2026-12-10T10:00:00Z");

    private static final Instant UPDATED_AT =
            Instant.parse("2026-12-10T11:00:00Z");

    private Order createOrder() {
        return Order.create(
                "Ciudad de México",
                "Puebla",
                CREATED_AT
        );
    }

    @Test
    void shouldCreateOrderWithInitialStatus() {

        Order order = createOrder();

        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(CREATED_AT, order.getCreatedAt());
        assertEquals(CREATED_AT, order.getUpdatedAt());
    }

    @Test
    void shouldStartTransportWithAssignment() {

        Order order = createOrder();

        order.changeStatus(
                OrderStatus.IN_TRANSIT,
                true,
                UPDATED_AT
        );

        assertEquals(OrderStatus.IN_TRANSIT, order.getStatus());
        assertEquals(UPDATED_AT, order.getUpdatedAt());
    }

    @Test
    void shouldRejectTransportWithoutAssignment() {

        Order order = createOrder();

        assertThrows(
                InvalidOrderTransitionException.class,
                () -> order.changeStatus(
                        OrderStatus.IN_TRANSIT,
                        false,
                        UPDATED_AT
                )
        );

        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(CREATED_AT, order.getUpdatedAt());
    }

    @Test
    void shouldRejectDirectDelivery() {

        Order order = createOrder();

        assertThrows(
                InvalidOrderTransitionException.class,
                () -> order.changeStatus(
                        OrderStatus.DELIVERED,
                        true,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldNotUpdateTimestampWhenStatusIsUnchanged() {

        Order order = createOrder();

        order.changeStatus(
                OrderStatus.CREATED,
                false,
                UPDATED_AT
        );

        assertEquals(CREATED_AT, order.getUpdatedAt());
    }

    @Test
    void shouldRejectBlankOrigin() {

        assertThrows(
                IllegalArgumentException.class,
                () -> Order.create("", "Puebla", CREATED_AT)
        );
    }

    @Test
    void shouldRejectBlankDestination() {

        assertThrows(
                IllegalArgumentException.class,
                () -> Order.create(
                        "Ciudad de México", "", CREATED_AT
                )
        );
    }

    @ParameterizedTest
    @CsvSource({
            "CREATED, CREATED, true",
            "CREATED, IN_TRANSIT, true",
            "CREATED, DELIVERED, false",
            "CREATED, CANCELLED, true",

            "IN_TRANSIT, CREATED, false",
            "IN_TRANSIT, IN_TRANSIT, true",
            "IN_TRANSIT, DELIVERED, true",
            "IN_TRANSIT, CANCELLED, false",

            "DELIVERED, CREATED, false",
            "DELIVERED, IN_TRANSIT, false",
            "DELIVERED, DELIVERED, true",
            "DELIVERED, CANCELLED, false",

            "CANCELLED, CREATED, false",
            "CANCELLED, IN_TRANSIT, false",
            "CANCELLED, DELIVERED, false",
            "CANCELLED, CANCELLED, true"
    })
    void shouldValidateAllStatusTransitions(
            OrderStatus current,
            OrderStatus target,
            boolean expected
    ) {

        assertEquals(
                expected,
                current.canTransitionTo(target)
        );
    }
}
