package com.storesphere.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/**
 * Centralized Servlet exception handler returning sanitized RFC 7807 Problem JSON responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

    @ExceptionHandler(StoreSphereException.class)
    public ResponseEntity<ApiError> handleDomainException(
            StoreSphereException ex,
            HttpServletRequest request
    ) {
        if (ex.getStatus().is5xxServerError()) {
            log.error("Server domain error [{}] on {}: {}", ex.getErrorCode(), request.getRequestURI(), ex.getMessage(), ex);
        } else {
            log.warn("Client domain error [{}] on {}: {}", ex.getErrorCode(), request.getRequestURI(), ex.getMessage());
        }
        return build(ex.getStatus(), ex.getTitle(), ex.getMessage(), request, ex.getErrorCode(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        List<ApiError.FieldViolation> violations = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(err -> new ApiError.FieldViolation(err.getField(), err.getDefaultMessage()))
                .toList();

        return build(
                HttpStatus.BAD_REQUEST,
                "Validation Failed",
                "One or more request fields failed validation.",
                request,
                "VALIDATION_ERROR",
                violations
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        List<ApiError.FieldViolation> violations = ex.getConstraintViolations()
                .stream()
                .map(v -> new ApiError.FieldViolation(v.getPropertyPath().toString(), v.getMessage()))
                .toList();

        return build(
                HttpStatus.BAD_REQUEST,
                "Constraint Violation",
                "Request parameters failed constraint validation.",
                request,
                "CONSTRAINT_VIOLATION",
                violations
        );
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingRequestHeaderException.class
    })
    public ResponseEntity<ApiError> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        log.warn("Malformed request on {}: {}", request.getRequestURI(), ex.getMessage());
        return build(
                HttpStatus.BAD_REQUEST,
                "Malformed Request",
                "Request payload or header format is invalid.",
                request,
                "MALFORMED_REQUEST",
                null
        );
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> handleOptimisticLock(
            OptimisticLockingFailureException ex,
            HttpServletRequest request
    ) {
        log.warn("Optimistic lock conflict on {}: {}", request.getRequestURI(), ex.getMessage());
        return build(
                HttpStatus.CONFLICT,
                "Concurrent Modification Conflict",
                "The resource was modified concurrently by another request. Please retry.",
                request,
                "CONCURRENT_MODIFICATION",
                null
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        log.warn("Data integrity violation on {}", request.getRequestURI(), ex);
        return build(
                HttpStatus.CONFLICT,
                "Data Integrity Conflict",
                "Operation conflicts with an existing record or constraint.",
                request,
                "DATA_INTEGRITY_CONFLICT",
                null
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnhandled(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {}", request.getRequestURI(), ex);
        return build(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                "An unexpected error occurred. Reference correlationId when contacting support.",
                request,
                "INTERNAL_SERVER_ERROR",
                null
        );
    }

    private ResponseEntity<ApiError> build(
            HttpStatus status,
            String title,
            String detail,
            HttpServletRequest request,
            String errorCode,
            List<ApiError.FieldViolation> violations
    ) {
        ApiError body = ApiError.of(
                status.value(),
                title,
                detail,
                request != null ? request.getRequestURI() : null,
                errorCode,
                MDC.get("correlationId"),
                violations
        );
        return ResponseEntity.status(status).contentType(PROBLEM_JSON).body(body);
    }
}
