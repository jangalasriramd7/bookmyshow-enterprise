package com.bms.payment;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class PaymentOrchestrationService {
    private final PaymentAttemptCreator creator;
    private final PaymentGateway gateway;
    private final PaymentGatewayInvoker gatewayInvoker;
    private final PaymentStateService stateService;

    public PaymentOrchestrationService(PaymentAttemptCreator creator,
            PaymentGateway gateway, PaymentGatewayInvoker gatewayInvoker, PaymentStateService stateService) {
        this.creator=creator; this.gateway=gateway; this.gatewayInvoker=gatewayInvoker; this.stateService=stateService;
    }

    public PaymentResponse initiate(CreatePaymentRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length()>160)
            throw new IllegalArgumentException("A valid Idempotency-Key header is required");
        if (!gateway.providerCode().equalsIgnoreCase(request.provider()))
            throw new IllegalArgumentException("Unsupported provider: " + request.provider());

        String hash=hash(request);
        PaymentAttempt attempt;
        try {
            attempt=creator.create(request, idempotencyKey, hash);
        } catch (DataIntegrityViolationException duplicate) {
            attempt=creator.findByKey(idempotencyKey);
            if (!MessageDigest.isEqual(attempt.getRequestHash().getBytes(StandardCharsets.UTF_8),
                                      hash.getBytes(StandardCharsets.UTF_8))) {
                throw new IdempotencyConflictException("Idempotency key was already used with a different request");
            }
        }

        if (attempt.getStatus()==PaymentStatus.CAPTURED || attempt.getStatus()==PaymentStatus.FAILED
                || attempt.getStatus()==PaymentStatus.REFUNDED) return response(attempt);

        // Re-query before retry. The provider must enforce the same key across process restarts.
        ProviderResult result=gatewayInvoker.initiateOrLookup(attempt);
        if (result==null) return response(attempt); // circuit open: leave state recoverable
        return stateService.applyProviderResult(attempt.getId(), result);
    }

    public boolean processWebhook(String provider, ProviderWebhook event) {
        return stateService.processWebhook(provider, event);
    }

    public PaymentResponse refund(java.util.UUID paymentId, String refundKey) {
        return stateService.refund(paymentId, gateway, refundKey);
    }

    private String hash(CreatePaymentRequest r) {
        try {
            String canonical=r.bookingId()+"|"+r.customerId()+"|"+r.amount().stripTrailingZeros().toPlainString()
                +"|"+r.currency().toUpperCase()+"|"+r.provider().toUpperCase();
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
    private PaymentResponse response(PaymentAttempt p) {
        return new PaymentResponse(p.getId(), p.getBookingId(), p.getStatus().name(),
            p.getProviderReference(), p.getIdempotencyKey(), p.getCurrency(), p.getAmount());
    }
}
