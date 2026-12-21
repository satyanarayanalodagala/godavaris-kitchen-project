package com.godavariskitchen.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.validation.ConstraintViolationException;

import com.godavariskitchen.dto.common.ApiResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ==========================================
    // 401 / 403 - SECURITY AUTHORIZATION ERROR
    // ==========================================

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthorizationDeniedException(
            AuthorizationDeniedException exception) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            return buildResponse(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required to access this resource");
        }

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource");
    }

    // ==========================================
    // 403 - ACCESS DENIED
    // ==========================================

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(
            AccessDeniedException exception) {

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource");
    }

    // ==========================================
    // 400 - VALIDATION ERROR
    // ==========================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(
            MethodArgumentNotValidException exception) {

        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("Invalid request");

        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    // ==========================================
    // 400 - CONSTRAINT VIOLATION
    // ==========================================

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolationException(
            ConstraintViolationException exception) {

        String message = exception.getConstraintViolations()
                .stream()
                .findFirst()
                .map(violation -> violation.getMessage())
                .orElse("Invalid request");

        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    // ==========================================
    // 400 - ILLEGAL ARGUMENT
    // ==========================================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgumentException(
            IllegalArgumentException exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            message = "Invalid request";
        }

        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    // ==========================================
    // 400 - ILLEGAL STATE / INVALID LIFECYCLE TRANSITION
    // ==========================================

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalStateException(
            IllegalStateException exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            message = "Invalid operation requested";
        }

        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    // ==========================================
    // 400 - INVALID JSON / REQUEST BODY
    // ==========================================

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException exception) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid request body");
    }

    // ==========================================
    // 400 - INVALID PARAMETER TYPE
    // ==========================================

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentTypeMismatchException(
            MethodArgumentTypeMismatchException exception) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid request parameter");
    }

    // ==========================================
    // 404 - RESOURCE NOT FOUND
    // ==========================================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleResourceNotFoundException(
            ResourceNotFoundException exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            message = "Resource not found";
        }

        return buildResponse(HttpStatus.NOT_FOUND, message);
    }

    // ==========================================
    // 409 - DUPLICATE RESOURCE
    // ==========================================

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateResourceException(
            DuplicateResourceException exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            message = "Resource already exists";
        }

        return buildResponse(HttpStatus.CONFLICT, message);
    }

    // ==========================================
    // 409 - DATABASE INTEGRITY VIOLATION
    // ==========================================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolationException(
            DataIntegrityViolationException exception) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "The requested operation violates a data constraint");
    }

    // ==========================================
    // BUSINESS RUNTIME EXCEPTIONS
    // ==========================================

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentialsException(
            BadCredentialsException exception) {

        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password");
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<Void>> handleRuntimeException(
            RuntimeException exception) {

        String message = exception.getMessage();

        // 404 - NOT FOUND
        if ("Reservation not found".equals(message)
                || "Menu item not found".equals(message)
                || "Order not found for this customer".equals(message)
                || (message != null
                    && (message.startsWith(
                            "About Restaurant not found with ID: ")
                        || message.startsWith(
                            "Restaurant Story not found with ID: ")))) {

            return buildResponse(HttpStatus.NOT_FOUND, message);
        }

        // 403 - FORBIDDEN
        if ("You are not allowed to view this reservation"
                .equals(message)
                || "You are not allowed to update this reservation"
                        .equals(message)
                || "You are not allowed to cancel this reservation"
                        .equals(message)) {

            return buildResponse(HttpStatus.FORBIDDEN, message);
        }

        // 400 - INVALID BUSINESS OPERATION
        if ("Cancelled reservation cannot be updated"
                .equals(message)
                || "Reservation is already cancelled"
                        .equals(message)) {

            return buildResponse(HttpStatus.BAD_REQUEST, message);
        }

        // 500 - UNKNOWN RUNTIME EXCEPTION
        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred");
    }

    // ==========================================
    // 500 - UNEXPECTED ERROR
    // ==========================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(
            Exception exception) {

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred");
    }

    // ==========================================
    // COMMON RESPONSE BUILDER
    // ==========================================

    private ResponseEntity<ApiResponse<Void>> buildResponse(
            HttpStatus status,
            String message) {

        ApiResponse<Void> response =
                ApiResponse.<Void>builder()
                        .success(false)
                        .message(message)
                        .data(null)
                        .build();

        return ResponseEntity.status(status).body(response);
    }
}