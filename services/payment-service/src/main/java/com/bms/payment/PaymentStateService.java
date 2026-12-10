package com.bms.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentStateService {
    private final PaymentAttemptRepository payments;
    private final PaymentOutboxRepository outbox;
    private final WebhookInboxRepository inbox;
    private final ObjectMapper mapper;

    public PaymentStateService(PaymentAttemptRepository payments, PaymentOutboxRepository outbox,
                               WebhookInboxRepository inbox, ObjectMapper mapper) {
        this.payments=payments; this.outbox=outbox; this.inbox=inbox; this.mapper=mapper;
    }

    @Transactional
    public PaymentResponse applyProviderResult(UUID paymentId, ProviderResult result) {
        PaymentAttempt payment=payments.findLockedById(paymentId).orElseThrow();
        transition(payment, result);
        payments.save(payment);
        return response(payment);
    }

    @Transactional
    public boolean processWebhook(String provider, ProviderWebhook event) {
        int claimed=inbox.claim(UUID.randomUUID(), provider, event.eventId(), event.paymentId());
        if (claimed==0) return false;
        PaymentAttempt payment=payments.findLockedById(event.paymentId()).orElseThrow();
        if (!payment.getProvider().equalsIgnoreCase(provider)) throw new IllegalArgumentException("Provider mismatch");
        transition(payment, new ProviderResult(event.status(), event.providerReference(),
            event.failureCode(), event.failureMessage()));
        payments.save(payment);
        inbox.markProcessed(provider, event.eventId());
        return true;
    }

    @Transactional
    public PaymentResponse refund(UUID paymentId, PaymentGateway gateway, String refundKey) {
        PaymentAttempt payment=payments.findLockedById(paymentId).orElseThrow();
        if (payment.getStatus()==PaymentStatus.REFUNDED) return response(payment);
        if (payment.getStatus()!=PaymentStatus.CAPTURED)
            throw new IllegalStateException("Only captured payments can be refunded");
        ProviderResult result=gateway.refund(payment, refundKey);
        if (!"REFUNDED".equalsIgnoreCase(result.status()))
            throw new IllegalStateException("Refund is not confirmed by provider");
        payment.refunded();
        outbox.save(new PaymentOutboxEvent("Payment", payment.getId().toString(), "PaymentRefunded",
            mapper.valueToTree(Map.of("eventId", UUID.randomUUID(), "paymentId", payment.getId(),
                "bookingId", payment.getBookingId(), "status", "REFUNDED",
                "providerReference", result.reference()==null ? "" : result.reference()))));
        return response(payment);
    }

    private void transition(PaymentAttempt payment, ProviderResult result) {
        if (payment.getStatus()==PaymentStatus.CAPTURED || payment.getStatus()==PaymentStatus.FAILED
                || payment.getStatus()==PaymentStatus.REFUNDED) return;
        if ("CAPTURED".equalsIgnoreCase(result.status()) || "SUCCEEDED".equalsIgnoreCase(result.status())) {
            payment.captured(result.reference());
            outbox.save(new PaymentOutboxEvent("Payment", payment.getId().toString(), "PaymentCaptured",
                mapper.valueToTree(Map.of("eventId", UUID.randomUUID(), "paymentId", payment.getId(),
                    "bookingId", payment.getBookingId(), "status", "CAPTURED",
                    "providerReference", result.reference()==null ? "" : result.reference()))));
        } else if ("FAILED".equalsIgnoreCase(result.status())) {
            payment.failed(result.failureCode(), result.failureMessage());
            outbox.save(new PaymentOutboxEvent("Payment", payment.getId().toString(), "PaymentFailed",
                mapper.valueToTree(Map.of("eventId", UUID.randomUUID(), "paymentId", payment.getId(),
                    "bookingId", payment.getBookingId(), "status", "FAILED",
                    "failureCode", result.failureCode()==null ? "" : result.failureCode()))));
        } else {
            payment.pending(result.reference());
        }
    }

    private PaymentResponse response(PaymentAttempt p) {
        return new PaymentResponse(p.getId(), p.getBookingId(), p.getStatus().name(),
            p.getProviderReference(), p.getIdempotencyKey(), p.getCurrency(), p.getAmount());
    }
}
