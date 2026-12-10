package com.bms.catalog;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
class CatalogExceptionHandler {
    @ExceptionHandler(CatalogNotFoundException.class)
    ResponseEntity<?> notFound(RuntimeException ex) { return response(404,"NOT_FOUND",ex.getMessage()); }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> badRequest(RuntimeException ex) { return response(400,"VALIDATION_ERROR",ex.getMessage()); }
    private ResponseEntity<?> response(int status,String code,String message) {
        return ResponseEntity.status(status).body(Map.of("timestamp",Instant.now(),"code",code,"message",message));
    }
}
