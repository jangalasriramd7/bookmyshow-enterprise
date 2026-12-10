package com.bms.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {
    private final PaymentOrchestrationService service;
    private final WebhookSignatureVerifier verifier;
    private final ObjectMapper mapper;

    public PaymentController(PaymentOrchestrationService service, WebhookSignatureVerifier verifier,
                             ObjectMapper mapper) {
        this.service=service; this.verifier=verifier; this.mapper=mapper;
    }

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PaymentResponse initiate(@RequestHeader("Idempotency-Key") String key,
                                    @Valid @RequestBody CreatePaymentRequest request,
                                    org.springframework.security.core.Authentication authentication) {
        return service.initiate(new CreatePaymentRequest(request.bookingId(), authentication.getName(),
            request.amount(), request.currency(), request.provider()), key);
    }

    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/payments/{paymentId}/refund")
    public PaymentResponse refund(@PathVariable UUID paymentId,
                                  @RequestHeader("Idempotency-Key") String refundKey) {
        return service.refund(paymentId, refundKey);
    }

    @PostMapping(value="/webhooks/{provider}", consumes=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> webhook(@PathVariable String provider,
            @RequestHeader(value="X-Provider-Signature", required=false) String signature,
            @RequestBody String rawBody) throws Exception {
        if (!verifier.verify(rawBody, signature))
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("code","INVALID_SIGNATURE"));
        ProviderWebhook event=mapper.readValue(rawBody, ProviderWebhook.class);
        if (event.eventId()==null || event.eventId().isBlank() || event.paymentId()==null
                || event.status()==null || event.status().isBlank())
            return ResponseEntity.badRequest().body(Map.of("code","INVALID_WEBHOOK_PAYLOAD"));
        boolean accepted=service.processWebhook(provider.toUpperCase(), event);
        return ResponseEntity.ok(Map.of("accepted", accepted, "duplicate", !accepted));
    }
}
