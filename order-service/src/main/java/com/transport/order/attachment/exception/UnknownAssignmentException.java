package com.transport.order.attachment.exception;

import java.util.UUID;

public class UnknownAssignmentException extends RuntimeException {

    public UnknownAssignmentException(UUID assignmentId) {
        super("No se encontró la asignación con id " + assignmentId);
    }
}
