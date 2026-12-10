package com.bms.payment;

import org.springframework.stereotype.Component;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * Deterministic local adapter only. Replace with a real provider adapter before production.
 * The map simulates provider-side idempotency within one process; it is not durable.
 */
@Component
public class StubPaymentGateway implements PaymentGateway {
    private final Map<String, ProviderResult> results = new ConcurrentHashMap<>();
    @Override public String providerCode() { return "STUB"; }

    @Override
    public ProviderResult initiate(PaymentAttempt payment, String key) {
        return results.computeIfAbsent(key, ignored ->
            new ProviderResult("PENDING", "stub-" + payment.getId(), null, null));
    }

    @Override
    public ProviderResult lookup(String key) { return results.get(key); }

    @Override
    public ProviderResult refund(PaymentAttempt payment, String key) {
        return results.computeIfAbsent(key, ignored ->
            new ProviderResult("REFUNDED", "stub-refund-" + payment.getId(), null, null));
    }
}
