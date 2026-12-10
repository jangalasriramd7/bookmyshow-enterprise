package com.bms.payment;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
class PaymentExceptionHandler {
    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<?> conflict(RuntimeException ex) {
        return ResponseEntity.status(409).body(body("IDEMPOTENCY_KEY_REUSED", ex.getMessage()));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> badRequest(RuntimeException ex) {
        return ResponseEntity.badRequest().body(body("VALIDATION_ERROR", ex.getMessage()));
    }
    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<?> invalidState(RuntimeException ex) {
        return ResponseEntity.status(409).body(body("INVALID_PAYMENT_STATE", ex.getMessage()));
    }
    @ExceptionHandler(java.util.NoSuchElementException.class)
    ResponseEntity<?> notFound(RuntimeException ex) {
        return ResponseEntity.status(404).body(body("PAYMENT_NOT_FOUND", ex.getMessage()));
    }
    private Map<String,Object> body(String code, String message) {
        return Map.of("timestamp", Instant.now(), "code", code, "message", message);
    }
}
