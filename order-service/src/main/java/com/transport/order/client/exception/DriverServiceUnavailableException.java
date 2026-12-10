package com.transport.order.client.exception;

public class DriverServiceUnavailableException extends RuntimeException {

    public DriverServiceUnavailableException() {
        super("El servicio de conductores no está disponible");
    }
}
