package com.transport.driver.exception;

import java.util.UUID;

public class DriverNotFoundException extends RuntimeException {
    public DriverNotFoundException(UUID id) {
        super("No se encontró el conductor con ID:" + id);
    }
}
