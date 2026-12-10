package com.transport.order.order.service;

import com.transport.order.assignment.repository.AssignmentRepository;
import com.transport.order.order.dto.CreateOrderRequest;
import com.transport.order.order.dto.OrderFilter;
import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.dto.PageResponse;
import com.transport.order.order.dto.UpdateOrderStatusRequest;
import com.transport.order.order.exception.InvalidSearchCriteriaException;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.mapper.OrderMapper;
import com.transport.order.order.model.Order;
import com.transport.order.order.repository.OrderRepository;
import com.transport.order.order.repository.OrderSpecifications;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrderService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("createdAt", "updatedAt", "status", "origin", "destination");

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final AssignmentRepository assignmentRepository;
    private final Clock clock;

    public OrderService(
            OrderRepository orderRepository,
            OrderMapper orderMapper,
            AssignmentRepository assignmentRepository,
            Clock clock
    ) {
        this.orderRepository = orderRepository;
        this.orderMapper = orderMapper;
        this.assignmentRepository = assignmentRepository;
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

    public PageResponse<OrderResponse> search(
            OrderFilter filter,
            int page,
            int size,
            String sort
    ) {

        validateDateRange(filter);

        return PageResponse.from(
                orderRepository.findAll(
                                OrderSpecifications.matching(filter),
                                toPageable(page, size, sort)
                        )
                        .map(orderMapper::toResponse)
        );
    }

    @Transactional
    public OrderResponse changeStatus(
            UUID id,
            UpdateOrderStatusRequest request
    ) {

        Order order = orderRepository.findWithLockById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        boolean hasAssignment = assignmentRepository.existsByOrderId(id);

        order.changeStatus(
                request.status(),
                hasAssignment,
                Instant.now(clock)
        );

        return orderMapper.toResponse(order);
    }

    private void validateDateRange(OrderFilter filter) {

        if (filter.createdFrom() != null
                && filter.createdTo() != null
                && !filter.createdFrom().isBefore(filter.createdTo())) {

            throw new InvalidSearchCriteriaException(
                    "La fecha inicial debe ser anterior a la fecha final"
            );
        }
    }

    private Pageable toPageable(int page, int size, String sort) {

        if (page < 0 || (long) page * size > Integer.MAX_VALUE) {
            throw new InvalidSearchCriteriaException(
                    "El número de página está fuera de rango"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidSearchCriteriaException(
                    "El tamaño de página debe estar entre 1 y " + MAX_PAGE_SIZE
            );
        }

        return PageRequest.of(page, size, toSort(sort));
    }

    private Sort toSort(String sort) {

        String[] parts = sort.split(",", -1);

        if (parts.length > 2 || !SORTABLE_FIELDS.contains(parts[0])) {
            throw new InvalidSearchCriteriaException(
                    "El ordenamiento solicitado no es válido"
            );
        }

        Sort.Direction direction = parts.length == 1
                ? Sort.Direction.ASC
                : Sort.Direction.fromOptionalString(parts[1])
                .orElseThrow(() -> new InvalidSearchCriteriaException(
                        "La dirección de ordenamiento no es válida"
                ));

        return Sort.by(direction, parts[0])
                .and(Sort.by(Sort.Direction.ASC, "id"));
    }
}
