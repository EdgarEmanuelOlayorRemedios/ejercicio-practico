package com.transport.driver.exception;

public class DuplicateLicenseException extends RuntimeException {
    public DuplicateLicenseException() {
        super("el numero de licencia ya se encuentra registrado");
    }

    public DuplicateLicenseException(Throwable cause) {
        super("El numéro de licencia ya se encuentra registrado", cause);
    }
}
