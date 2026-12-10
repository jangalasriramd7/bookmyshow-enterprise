package com.bms.payment;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
public class PaymentAttemptCreator {
    private final PaymentAttemptRepository repository;
    public PaymentAttemptCreator(PaymentAttemptRepository repository) { this.repository=repository; }

    @Transactional
    public PaymentAttempt create(CreatePaymentRequest request, String key, String hash) {
        return repository.saveAndFlush(new PaymentAttempt(UUID.randomUUID(), request.bookingId(),
            request.customerId(), key, hash, request.provider().toUpperCase(),
            request.amount(), request.currency().toUpperCase()));
    }

    @Transactional(readOnly=true)
    public PaymentAttempt findByKey(String key) {
        return repository.findByIdempotencyKey(key).orElseThrow();
    }
}
