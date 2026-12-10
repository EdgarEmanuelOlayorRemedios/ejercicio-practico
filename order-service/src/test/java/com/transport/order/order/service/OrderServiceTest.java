package com.transport.order.order.service;

import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.order.dto.CreateOrderRequest;
import com.transport.order.order.dto.OrderFilter;
import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.dto.PageResponse;
import com.transport.order.order.dto.UpdateOrderStatusRequest;
import com.transport.order.order.exception.InvalidOrderTransitionException;
import com.transport.order.order.exception.InvalidSearchCriteriaException;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.mapper.OrderMapper;
import com.transport.order.order.model.Order;
import com.transport.order.order.model.OrderStatus;
import com.transport.order.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

    @Mock
    private AssignmentRepository assignmentRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository,
                Mappers.getMapper(OrderMapper.class),
                assignmentRepository,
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

    @Test
    void shouldStartTransportWhenOrderHasAssignment() {

        when(orderRepository.findWithLockById(id))
                .thenReturn(Optional.of(createOrder()));
        when(assignmentRepository.existsByOrderId(id)).thenReturn(true);

        OrderResponse response = changeStatus(OrderStatus.IN_TRANSIT);

        assertEquals(OrderStatus.IN_TRANSIT, response.status());
        assertEquals(NOW, response.updatedAt());
    }

    @Test
    void shouldSearchWithStableSort() {

        ArgumentCaptor<Pageable> pageable =
                ArgumentCaptor.forClass(Pageable.class);

        when(orderRepository.findAll(
                ArgumentMatchers.<Specification<Order>>any(),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(createOrder())));

        PageResponse<OrderResponse> response =
                orderService.search(emptyFilter(), 0, 20, "createdAt,desc");

        verify(orderRepository).findAll(
                ArgumentMatchers.<Specification<Order>>any(),
                pageable.capture()
        );
        assertEquals(1, response.content().size());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(20, pageable.getValue().getPageSize());
        assertEquals(
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id")),
                pageable.getValue().getSort()
        );
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = ';',
            value = {
                    "-1; 20; createdAt,desc",
                    "2147483647; 100; createdAt,desc",
                    "0; 0; createdAt,desc",
                    "0; 101; createdAt,desc",
                    "0; 20; id,asc",
                    "0; 20; createdAt,sideways",
                    "0; 20; createdAt,desc,origin"
            }
    )
    void shouldRejectInvalidPagination(int page, int size, String sort) {

        assertThrows(
                InvalidSearchCriteriaException.class,
                () -> orderService.search(emptyFilter(), page, size, sort)
        );

        verifyNoInteractions(orderRepository);
    }

    @ParameterizedTest
    @CsvSource({
            "2026-12-10T10:00:00Z, 2026-12-10T10:00:00Z",
            "2026-12-11T10:00:00Z, 2026-12-10T10:00:00Z"
    })
    void shouldRejectInvalidDateRange(Instant from, Instant to) {

        OrderFilter filter = new OrderFilter(null, null, null, from, to);

        assertThrows(
                InvalidSearchCriteriaException.class,
                () -> orderService.search(filter, 0, 20, "createdAt")
        );

        verifyNoInteractions(orderRepository);
    }

    private OrderFilter emptyFilter() {
        return new OrderFilter(null, null, null, null, null);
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
