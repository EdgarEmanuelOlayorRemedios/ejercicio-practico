package com.transport.order.assignment.exception;

import java.util.UUID;

public class AssignmentNotFoundException extends RuntimeException {
    public AssignmentNotFoundException(UUID orderId) {
        super("No se encontró una asignación para la orden " + orderId);
    }
}
