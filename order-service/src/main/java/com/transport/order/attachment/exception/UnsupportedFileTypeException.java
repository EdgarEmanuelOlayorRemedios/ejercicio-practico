package com.transport.order.attachment.exception;

public class UnsupportedFileTypeException extends RuntimeException {

    public UnsupportedFileTypeException() {
        super("Solo se admiten archivos PDF, PNG o JPG cuyo contenido coincida con su extensión");
    }
}
