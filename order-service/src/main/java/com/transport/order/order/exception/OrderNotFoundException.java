package com.transport.order.order.exception;

import java.util.UUID;

public class OrderNotFoundException extends RuntimeException {
    public OrderNotFoundException(UUID id) {
        super("No se encontró la orden con id " + id);
    }
}
