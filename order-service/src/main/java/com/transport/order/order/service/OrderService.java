package com.transport.order.order.service;

import com.transport.order.order.dto.CreateOrderRequest;
import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.dto.UpdateOrderStatusRequest;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.mapper.OrderMapper;
import com.transport.order.order.model.Order;
import com.transport.order.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrderService {
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final Clock clock;

    public OrderService(
            OrderRepository orderRepository,
            OrderMapper orderMapper,
            Clock clock
    ) {
        this.orderRepository = orderRepository;
        this.orderMapper = orderMapper;
        this.clock = clock;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {

        Order order = Order.create(
                request.origin().strip(),
                request.destination().strip(),
                Instant.now(clock)
        );

        return orderMapper.toResponse(orderRepository.save(order));
    }

    public OrderResponse findById(UUID id) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse changeStatus(
            UUID id,
            UpdateOrderStatusRequest request
    ) {

        Order order = orderRepository.findWithLockById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        boolean hasAssignment = false;

        order.changeStatus(
                request.status(),
                hasAssignment,
                Instant.now(clock)
        );

        return orderMapper.toResponse(order);
    }
}
