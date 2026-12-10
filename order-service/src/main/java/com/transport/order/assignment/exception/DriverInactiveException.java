package com.transport.order.assignment.exception;

import java.util.UUID;

public class DriverInactiveException extends RuntimeException {
    public DriverInactiveException(UUID driverId) {
        super("El conductor no se encuentra activo: " + driverId);
    }
}
