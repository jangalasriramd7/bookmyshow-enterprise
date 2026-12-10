package com.bms.payment;
class IdempotencyConflictException extends RuntimeException {
    IdempotencyConflictException(String message) { super(message); }
}
