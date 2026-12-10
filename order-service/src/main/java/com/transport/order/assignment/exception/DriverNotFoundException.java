package com.transport.order.assignment.exception;

import java.util.UUID;

public class DriverNotFoundException extends RuntimeException {
    public DriverNotFoundException(UUID driverId) {
        super("No se encontró el conductor con id " + driverId);
    }
}
