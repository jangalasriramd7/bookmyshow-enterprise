package com.bms.payment;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Component;

@Component
public class PaymentGatewayInvoker {
    private final PaymentGateway gateway;
    public PaymentGatewayInvoker(PaymentGateway gateway) { this.gateway=gateway; }

    @CircuitBreaker(name="paymentGateway", fallbackMethod="unavailable")
    public ProviderResult initiateOrLookup(PaymentAttempt payment) {
        ProviderResult previous=gateway.lookup(payment.getProviderIdempotencyKey());
        return previous!=null ? previous : gateway.initiate(payment, payment.getProviderIdempotencyKey());
    }

    private ProviderResult unavailable(PaymentAttempt payment, Throwable error) {
        return null;
    }
}
