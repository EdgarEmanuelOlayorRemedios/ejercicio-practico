package com.transport.order.client.exception;

public class DriverServiceTimeoutException extends RuntimeException {

    public DriverServiceTimeoutException() {
        super("El servicio de conductores no respondió a tiempo");
    }
}
