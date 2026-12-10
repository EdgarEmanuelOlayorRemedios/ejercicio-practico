package com.transport.order.attachment.exception;

public class FileTooLargeException extends RuntimeException {

    public FileTooLargeException() {
        super("El archivo supera el tamaño máximo permitido de 10 MB");
    }
}
