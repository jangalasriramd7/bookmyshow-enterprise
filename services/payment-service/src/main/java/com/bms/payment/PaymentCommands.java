package com.bms.payment;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

record CreatePaymentRequest(@NotNull UUID bookingId, String customerId,
    @NotNull @DecimalMin("0.01") BigDecimal amount,
    @NotBlank @Pattern(regexp="[A-Z]{3}") String currency,
    @NotBlank String provider) {}
record PaymentResponse(UUID paymentId, UUID bookingId, String status, String providerReference,
    String idempotencyKey, String currency, BigDecimal amount) {}
record ProviderResult(String status, String reference, String failureCode, String failureMessage) {}
record ProviderWebhook(@NotBlank String eventId, @NotNull UUID paymentId, @NotBlank String status, String providerReference,
    String failureCode, String failureMessage) {}
