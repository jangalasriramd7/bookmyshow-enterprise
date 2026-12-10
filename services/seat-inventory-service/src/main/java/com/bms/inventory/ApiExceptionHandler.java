package com.bms.inventory;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;

@ResponseStatus(HttpStatus.CONFLICT)
class SeatUnavailableException extends RuntimeException {
    SeatUnavailableException(String message) { super(message); }
}
@ResponseStatus(HttpStatus.CONFLICT)
class HoldExpiredException extends RuntimeException {
    HoldExpiredException(String message) { super(message); }
}

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(SeatUnavailableException.class)
    ResponseEntity<?> unavailable(RuntimeException ex) {
        return ResponseEntity.status(409).body(body("SEAT_UNAVAILABLE", ex.getMessage()));
    }
    @ExceptionHandler(HoldExpiredException.class)
    ResponseEntity<?> expired(RuntimeException ex) {
        return ResponseEntity.status(409).body(body("HOLD_EXPIRED", ex.getMessage()));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> badRequest(RuntimeException ex) {
        return ResponseEntity.badRequest().body(body("VALIDATION_ERROR", ex.getMessage()));
    }
    private Map<String,Object> body(String code, String message) {
        return Map.of("timestamp", Instant.now(), "code", code, "message", message);
    }
}
