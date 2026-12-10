package com.bms.booking;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
class BookingExceptionHandler {
    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<?> notFound(RuntimeException ex) {
        return ResponseEntity.status(404).body(body("BOOKING_NOT_FOUND", ex.getMessage()));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> badRequest(RuntimeException ex) {
        return ResponseEntity.badRequest().body(body("VALIDATION_ERROR", ex.getMessage()));
    }
    @ExceptionHandler(org.springframework.web.client.HttpClientErrorException.Conflict.class)
    ResponseEntity<?> conflict(RuntimeException ex) {
        return ResponseEntity.status(409).body(body("SEAT_UNAVAILABLE", ex.getMessage()));
    }
    @ExceptionHandler(org.springframework.web.client.RestClientException.class)
    ResponseEntity<?> dependencyFailure(RuntimeException ex) {
        return ResponseEntity.status(503).body(body("INVENTORY_UNAVAILABLE", "Seat inventory is temporarily unavailable"));
    }
    private Map<String,Object> body(String code, String message) {
        return Map.of("timestamp", Instant.now(), "code", code, "message", message);
    }
}
