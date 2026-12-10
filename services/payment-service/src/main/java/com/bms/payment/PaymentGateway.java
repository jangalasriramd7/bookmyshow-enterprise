package com.bms.payment;

public interface PaymentGateway {
    String providerCode();
    ProviderResult initiate(PaymentAttempt payment, String providerIdempotencyKey);
    ProviderResult lookup(String providerIdempotencyKey);
    ProviderResult refund(PaymentAttempt payment, String refundIdempotencyKey);
}
