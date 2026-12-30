package com.rentwheels.booking.exception;

import com.rentwheels.booking.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.HashMap;
import java.util.Map;

public class AppException extends RuntimeException {
    private final HttpStatus status;
    public AppException(HttpStatus status, String message) { super(message); this.status = status; }
    public HttpStatus getStatus() { return status; }

    @RestControllerAdvice
    public static class GlobalHandler {
        @ExceptionHandler(AppException.class)
        public ResponseEntity<ApiResponse<Void>> handleApp(AppException ex) {
            return ResponseEntity.status(ex.getStatus()).body(ApiResponse.error(ex.getMessage()));
        }
        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiResponse<Map<String, String>>> handleVal(MethodArgumentNotValidException ex) {
            Map<String, String> errs = new HashMap<>();
            for (FieldError fe : ex.getBindingResult().getFieldErrors()) errs.put(fe.getField(), fe.getDefaultMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Validation failed", errs));
        }
        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<ApiResponse<Void>> handleDenied(AccessDeniedException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error("Access denied"));
        }
        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiResponse<Void>> handleAny(Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.error(ex.getMessage()));
        }
    }
}
