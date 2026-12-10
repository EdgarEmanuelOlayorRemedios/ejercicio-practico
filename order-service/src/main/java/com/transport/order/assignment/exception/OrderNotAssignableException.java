package com.transport.order.assignment.exception;

import java.util.UUID;

public class OrderNotAssignableException extends RuntimeException {
    public OrderNotAssignableException(UUID orderId) {
        super("Solo se puede asignar un conductor a una orden en estado CREATED: " + orderId);
    }
}
