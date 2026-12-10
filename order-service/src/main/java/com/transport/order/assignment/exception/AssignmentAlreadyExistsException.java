package com.transport.order.assignment.exception;

import java.util.UUID;

public class AssignmentAlreadyExistsException extends RuntimeException {
    public AssignmentAlreadyExistsException(UUID orderId) {
        super("La orden ya tiene un conductor asignado: " + orderId);
    }
}
