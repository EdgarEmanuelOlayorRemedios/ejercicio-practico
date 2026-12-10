package com.transport.order.attachment.exception;

import java.util.UUID;

public class OrderCancelledException extends RuntimeException {

    public OrderCancelledException(UUID orderId) {
        super("No se admiten adjuntos en una orden cancelada: " + orderId);
    }
}
