package com.transport.order.order.exception;

import com.transport.order.assignment.exception.AssignmentAlreadyExistsException;
import com.transport.order.assignment.exception.AssignmentNotFoundException;
import com.transport.order.assignment.exception.DriverInactiveException;
import com.transport.order.assignment.exception.DriverNotFoundException;
import com.transport.order.assignment.exception.OrderNotAssignableException;
import com.transport.order.attachment.exception.FileTooLargeException;
import com.transport.order.attachment.exception.InvalidFileException;
import com.transport.order.attachment.exception.OrderCancelledException;
import com.transport.order.attachment.exception.UnknownAssignmentException;
import com.transport.order.attachment.exception.UnsupportedFileTypeException;
import com.transport.order.client.exception.DriverServiceInvalidResponseException;
import com.transport.order.client.exception.DriverServiceTimeoutException;
import com.transport.order.client.exception.DriverServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(OrderNotFoundException.class)
    public ProblemDetail handleOrderNotFound(
            OrderNotFoundException exception
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("Orden no encontrada");
        problem.setProperty("code", "ORDER_NOT_FOUND");

        return problem;
    }

    @ExceptionHandler(InvalidOrderTransitionException.class)
    public ProblemDetail handleInvalidTransition(
            InvalidOrderTransitionException exception
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Transición no permitida");
        problem.setProperty("code", "INVALID_ORDER_TRANSITION");

        return problem;
    }

    @ExceptionHandler(InvalidSearchCriteriaException.class)
    public ProblemDetail handleInvalidSearch(
            InvalidSearchCriteriaException exception
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage()
        );

        problem.setTitle("Criterios de búsqueda inválidos");
        problem.setProperty("code", "INVALID_SEARCH_CRITERIA");

        return problem;
    }

    @ExceptionHandler(DriverServiceUnavailableException.class)
    public ProblemDetail handleDriverServiceUnavailable(
            DriverServiceUnavailableException exception
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                exception.getMessage()
        );

        problem.setTitle("Servicio de conductores no disponible");
        problem.setProperty("code", "DRIVER_SERVICE_UNAVAILABLE");

        return problem;
    }

    @ExceptionHandler(DriverServiceTimeoutException.class)
    public ProblemDetail handleDriverServiceTimeout(
            DriverServiceTimeoutException exception
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.GATEWAY_TIMEOUT,
                exception.getMessage()
        );

        problem.setTitle("Tiempo de espera agotado");
        problem.setProperty("code", "DRIVER_SERVICE_TIMEOUT");

        return problem;
    }

    @ExceptionHandler(DriverServiceInvalidResponseException.class)
    public ProblemDetail handleDriverServiceInvalidResponse(
            DriverServiceInvalidResponseException exception
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                exception.getMessage()
        );

        problem.setTitle("Respuesta inválida de servicio remoto");
        problem.setProperty("code", "DRIVER_SERVICE_INVALID_RESPONSE");

        return problem;
    }

    @ExceptionHandler(OrderNotAssignableException.class)
    public ProblemDetail handleOrderNotAssignable(
            OrderNotAssignableException exception
    ) {

        return problem(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                "Orden no asignable",
                "ORDER_NOT_ASSIGNABLE"
        );
    }

    @ExceptionHandler(AssignmentAlreadyExistsException.class)
    public ProblemDetail handleAssignmentAlreadyExists(
            AssignmentAlreadyExistsException exception
    ) {

        return problem(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                "Orden ya asignada",
                "ASSIGNMENT_ALREADY_EXISTS"
        );
    }

    @ExceptionHandler(AssignmentNotFoundException.class)
    public ProblemDetail handleAssignmentNotFound(
            AssignmentNotFoundException exception
    ) {

        return problem(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                "Asignación no encontrada",
                "ASSIGNMENT_NOT_FOUND"
        );
    }

    @ExceptionHandler(DriverNotFoundException.class)
    public ProblemDetail handleDriverNotFound(
            DriverNotFoundException exception
    ) {

        return problem(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                "Conductor no encontrado",
                "DRIVER_NOT_FOUND"
        );
    }

    @ExceptionHandler(DriverInactiveException.class)
    public ProblemDetail handleDriverInactive(
            DriverInactiveException exception
    ) {

        return problem(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                "Conductor inactivo",
                "DRIVER_INACTIVE"
        );
    }

    @ExceptionHandler(InvalidFileException.class)
    public ProblemDetail handleInvalidFile(
            InvalidFileException exception
    ) {

        return problem(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                "Archivo inválido",
                "INVALID_FILE"
        );
    }

    @ExceptionHandler(UnsupportedFileTypeException.class)
    public ProblemDetail handleUnsupportedFileType(
            UnsupportedFileTypeException exception
    ) {

        return problem(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                exception.getMessage(),
                "Formato no admitido",
                "UNSUPPORTED_FILE_TYPE"
        );
    }

    @ExceptionHandler(FileTooLargeException.class)
    public ProblemDetail handleFileTooLarge(
            FileTooLargeException exception
    ) {

        return problem(
                HttpStatus.PAYLOAD_TOO_LARGE,
                exception.getMessage(),
                "Archivo demasiado grande",
                "FILE_TOO_LARGE"
        );
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = problem(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "La petición supera el tamaño máximo permitido",
                "Archivo demasiado grande",
                "FILE_TOO_LARGE"
        );

        return handleExceptionInternal(
                exception, problem, headers, HttpStatus.PAYLOAD_TOO_LARGE, request
        );
    }

    @ExceptionHandler(UnknownAssignmentException.class)
    public ProblemDetail handleUnknownAssignment(
            UnknownAssignmentException exception
    ) {

        return problem(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                "Asignación no encontrada",
                "ASSIGNMENT_NOT_FOUND"
        );
    }

    @ExceptionHandler(OrderCancelledException.class)
    public ProblemDetail handleOrderCancelled(
            OrderCancelledException exception
    ) {

        return problem(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                "Orden cancelada",
                "ORDER_CANCELLED"
        );
    }

    @ExceptionHandler(MultipartException.class)
    public ProblemDetail handleMultipart(
            MultipartException exception
    ) {

        return problem(
                HttpStatus.BAD_REQUEST,
                "La petición multipart es inválida",
                "Petición inválida",
                "INVALID_MULTIPART"
        );
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestPart(
            MissingServletRequestPartException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = problem(
                HttpStatus.BAD_REQUEST,
                "La parte file es obligatoria",
                "Archivo ausente",
                "MISSING_FILE"
        );

        return handleExceptionInternal(
                exception, problem, headers, status, request
        );
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = problem(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "El tipo de contenido de la petición no es admitido",
                "Tipo no admitido",
                "UNSUPPORTED_MEDIA_TYPE"
        );

        return handleExceptionInternal(
                exception, problem, headers, status, request
        );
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

        log.error("Error inesperado en order-service", exception);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno al procesar la petición"
        );

        problem.setTitle("Error interno");
        problem.setProperty("code", "INTERNAL_ERROR");

        return problem;
    }

    private ProblemDetail problem(
            HttpStatus status,
            String detail,
            String title,
            String code
    ) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);

        problem.setTitle(title);
        problem.setProperty("code", code);

        return problem;
    }

    public record FieldViolation(
            String field,
            String message
    ) {
    }
}
