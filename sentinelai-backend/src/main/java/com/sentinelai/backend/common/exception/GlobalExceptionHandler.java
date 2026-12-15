package com.sentinelai.backend.common.exception;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * Central translation point from Java/Spring exceptions to the frontend-facing
 * {@code ApiResponse<T>} error envelope ({@code success:false, message, data}).
 *
 * <p>Every feature module should throw {@link ApiException} subclasses (or let
 * Bean Validation / Spring's own exceptions surface) rather than building its
 * own error responses - this class is the single place that shapes them.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // --- Domain exceptions ---

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApiException(ApiException ex) {
        log.warn("{}: {}", ex.getErrorCode(), ex.getMessage());
        return ApiResponseFactory.error(ex.getErrorCode().getHttpStatus(), ex.getMessage());
    }

    // --- Bean Validation (request body) ---

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<List<FieldErrorDetail>>> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldErrorDetail)
                .toList();
        return ApiResponseFactory.error(HttpStatus.BAD_REQUEST, "Validation failed", details);
    }

    // --- Bean Validation (path variables / request params annotated with constraints) ---

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<List<FieldErrorDetail>>> handleConstraintViolation(ConstraintViolationException ex) {
        List<FieldErrorDetail> details = ex.getConstraintViolations().stream()
                .map(this::toFieldErrorDetail)
                .toList();
        return ApiResponseFactory.error(HttpStatus.BAD_REQUEST, "Validation failed", details);
    }

    // --- Malformed JSON body ---

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        log.debug("Malformed request body", ex);
        return ApiResponseFactory.error(HttpStatus.BAD_REQUEST, "Malformed request body");
    }

    // --- Missing/mismatched request params ---

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParam(MissingServletRequestParameterException ex) {
        return ApiResponseFactory.error(HttpStatus.BAD_REQUEST, "Missing required parameter: " + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ApiResponseFactory.error(HttpStatus.BAD_REQUEST,
                "Invalid value for parameter '" + ex.getName() + "'");
    }

    // --- MongoDB unique index violation ---

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateKey(DuplicateKeyException ex) {
        log.warn("Duplicate key violation: {}", ex.getMessage());
        return ApiResponseFactory.error(HttpStatus.CONFLICT, "Resource already exists");
    }

    // --- Security (scaffold-aware: these won't fire until the Auth module wires real security) ---

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        return ApiResponseFactory.error(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return ApiResponseFactory.error(HttpStatus.FORBIDDEN, "You do not have permission to perform this action");
    }

    // --- Routing ---

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleNotFound(Exception ex) {
        return ApiResponseFactory.error(HttpStatus.NOT_FOUND, "The requested endpoint does not exist");
    }

    // --- Fallback ---

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
        log.error("Unhandled exception", ex);
        return ApiResponseFactory.error(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
    }

    // --- helpers ---

    private FieldErrorDetail toFieldErrorDetail(FieldError fieldError) {
        Object rejected = isSensitiveField(fieldError.getField()) ? "[REDACTED]" : fieldError.getRejectedValue();
        return new FieldErrorDetail(fieldError.getField(), fieldError.getDefaultMessage(), rejected);
    }

    private FieldErrorDetail toFieldErrorDetail(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        Object invalid = isSensitiveField(path) ? "[REDACTED]" : violation.getInvalidValue();
        return new FieldErrorDetail(path, violation.getMessage(), invalid);
    }

    private boolean isSensitiveField(String fieldName) {
        if (fieldName == null) {
            return false;
        }
        String lower = fieldName.toLowerCase();
        return lower.contains("password")
                || lower.contains("token")
                || lower.contains("secret")
                || lower.contains("credential")
                || lower.contains("apikey");
    }
}
