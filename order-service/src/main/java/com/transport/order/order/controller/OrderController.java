package com.transport.order.order.controller;

import com.transport.order.order.dto.CreateOrderRequest;
import com.transport.order.order.dto.OrderFilter;
import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.dto.PageResponse;
import com.transport.order.order.dto.UpdateOrderStatusRequest;
import com.transport.order.order.model.OrderStatus;
import com.transport.order.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request
    ) {

        OrderResponse response = orderService.create(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> findById(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(orderService.findById(id));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OrderResponse>> search(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) Instant createdFrom,
            @RequestParam(required = false) Instant createdTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {

        OrderFilter filter = new OrderFilter(
                status, origin, destination, createdFrom, createdTo
        );

        return ResponseEntity.ok(
                orderService.search(filter, page, size, sort)
        );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {

        return ResponseEntity.ok(orderService.changeStatus(id, request));
    }
}
