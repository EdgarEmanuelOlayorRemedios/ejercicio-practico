package com.transport.order.client.exception;

public class DriverServiceInvalidResponseException extends RuntimeException {

    public DriverServiceInvalidResponseException() {
        super("El servicio de conductores devolvió una respuesta inválida");
    }
}
