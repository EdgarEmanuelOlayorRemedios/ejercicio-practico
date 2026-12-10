package com.transport.order.order.service;

import com.transport.order.order.dto.CreateOrderRequest;
import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.dto.UpdateOrderStatusRequest;
import com.transport.order.order.exception.InvalidOrderTransitionException;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.mapper.OrderMapper;
import com.transport.order.order.model.Order;
import com.transport.order.order.model.OrderStatus;
import com.transport.order.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final Instant CREATED_AT =
            Instant.parse("2026-12-10T10:00:00Z");

    private static final Instant NOW =
            Instant.parse("2026-12-10T11:00:00Z");

    private final UUID id = UUID.randomUUID();

    @Mock
    private OrderRepository orderRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository,
                Mappers.getMapper(OrderMapper.class),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void shouldCreateOrderWithStrippedValues() {

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.create(
                new CreateOrderRequest("  Ciudad de México ", " Puebla  ")
        );

        assertEquals("Ciudad de México", response.origin());
        assertEquals("Puebla", response.destination());
        assertEquals(OrderStatus.CREATED, response.status());
        assertEquals(NOW, response.createdAt());
        assertEquals(NOW, response.updatedAt());
    }

    @Test
    void shouldFindOrderById() {

        when(orderRepository.findById(id))
                .thenReturn(Optional.of(createOrder()));

        OrderResponse response = orderService.findById(id);

        assertEquals("Puebla", response.destination());
    }

    @Test
    void shouldRejectUnknownOrderOnFind() {

        when(orderRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> orderService.findById(id)
        );
    }

    @Test
    void shouldRejectUnknownOrderOnStatusChange() {

        when(orderRepository.findWithLockById(id))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> changeStatus(OrderStatus.CANCELLED)
        );
    }

    @Test
    void shouldCancelCreatedOrder() {

        when(orderRepository.findWithLockById(id))
                .thenReturn(Optional.of(createOrder()));

        OrderResponse response = changeStatus(OrderStatus.CANCELLED);

        assertEquals(OrderStatus.CANCELLED, response.status());
        assertEquals(NOW, response.updatedAt());
    }

    @Test
    void shouldKeepTimestampWhenStatusIsUnchanged() {

        when(orderRepository.findWithLockById(id))
                .thenReturn(Optional.of(createOrder()));

        OrderResponse response = changeStatus(OrderStatus.CREATED);

        assertEquals(CREATED_AT, response.updatedAt());
    }

    @ParameterizedTest
    @EnumSource(
            value = OrderStatus.class,
            names = {"IN_TRANSIT", "DELIVERED"}
    )
    void shouldRejectForbiddenTransition(OrderStatus target) {

        Order order = createOrder();

        when(orderRepository.findWithLockById(id))
                .thenReturn(Optional.of(order));

        assertThrows(
                InvalidOrderTransitionException.class,
                () -> changeStatus(target)
        );

        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(CREATED_AT, order.getUpdatedAt());
    }

    private OrderResponse changeStatus(OrderStatus target) {
        return orderService.changeStatus(
                id,
                new UpdateOrderStatusRequest(target)
        );
    }

    private Order createOrder() {
        return Order.create("Ciudad de México", "Puebla", CREATED_AT);
    }
}
