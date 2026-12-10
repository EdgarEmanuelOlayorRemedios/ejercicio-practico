package com.transport.driver.exception;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(DriverNotFoundException.class)
    public ProblemDetail handleDriverNotFound(
            DriverNotFoundException exception
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("Conductor no encontrado");
        problem.setProperty("code", "DRIVER_NOT_FOUND");

        return problem;
    }

    @ExceptionHandler(DuplicateLicenseException.class)
    public ProblemDetail handleDuplicateLicense(
            DuplicateLicenseException exception
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Licencia duplicada");
        problem.setProperty("code", "DUPLICATE_LICENSE");

        return problem;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        List<FieldViolation> errors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new FieldViolation(
                        error.getField(),
                        error.getDefaultMessage()
                ))
                .toList();

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Uno o más campos contienen valores inválidos"
        );

        problem.setTitle("Error de validación");
        problem.setProperty("code", "VALIDATION_ERROR");
        problem.setProperty("errors", errors);

        return handleExceptionInternal(
                exception, problem, headers, status, request
        );
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la petición es inválido o está ausente"
        );

        problem.setTitle("Petición inválida");
        problem.setProperty("code", "INVALID_REQUEST_BODY");

        return handleExceptionInternal(
                exception, problem, headers, status, request
        );
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Uno de los parámetros tiene un formato inválido"
        );

        problem.setTitle("Parámetro inválido");
        problem.setProperty("code", "INVALID_PARAMETER");

        return handleExceptionInternal(
                exception, problem, headers, status, request
        );
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpectedException(
            Exception exception
    ) throws Exception {

        if (exception instanceof
                org.springframework.security.core.AuthenticationException
                || exception instanceof
                org.springframework.security.access.AccessDeniedException) {

            throw exception;
        }

        log.error("Error inesperado en driver-service", exception);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno al procesar la petición"
        );

        problem.setTitle("Error interno");
        problem.setProperty("code", "INTERNAL_ERROR");

        return problem;
    }

    public record FieldViolation(
            String field,
            String message
    ) {
    }
}
