package com.bms.payment;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="payment_attempt")
public class PaymentAttempt {
    @Id private UUID id;
    @Column(name="booking_id", nullable=false) private UUID bookingId;
    @Column(name="customer_id", nullable=false) private String customerId;
    @Column(name="idempotency_key", nullable=false, unique=true) private String idempotencyKey;
    @Column(name="request_hash", nullable=false) private String requestHash;
    @Column(nullable=false) private String provider;
    @Column(name="provider_reference") private String providerReference;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private PaymentStatus status;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal amount;
    @Column(nullable=false, length=3) private String currency;
    @Column(name="provider_idempotency_key") private String providerIdempotencyKey;
    @Column(name="failure_code") private String failureCode;
    @Column(name="failure_message") private String failureMessage;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    @Column(name="completed_at") private Instant completedAt;

    protected PaymentAttempt() {}
    public PaymentAttempt(UUID id, UUID bookingId, String customerId, String idempotencyKey,
                          String requestHash, String provider, BigDecimal amount, String currency) {
        this.id=id; this.bookingId=bookingId; this.customerId=customerId;
        this.idempotencyKey=idempotencyKey; this.requestHash=requestHash; this.provider=provider;
        this.amount=amount; this.currency=currency; this.status=PaymentStatus.CREATED;
        this.providerIdempotencyKey=idempotencyKey; this.createdAt=Instant.now(); this.updatedAt=this.createdAt;
    }
    public void pending(String reference) {
        this.status=PaymentStatus.PENDING; this.providerReference=reference; touch();
    }
    public void captured(String reference) {
        this.status=PaymentStatus.CAPTURED; this.providerReference=reference;
        this.completedAt=Instant.now(); touch();
    }
    public void failed(String code, String message) {
        this.status=PaymentStatus.FAILED; this.failureCode=code; this.failureMessage=message;
        this.completedAt=Instant.now(); touch();
    }
    public void refunded() { this.status=PaymentStatus.REFUNDED; touch(); }
    private void touch() { this.updatedAt=Instant.now(); }
    public UUID getId() { return id; }
    public UUID getBookingId() { return bookingId; }
    public String getCustomerId() { return customerId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getRequestHash() { return requestHash; }
    public String getProvider() { return provider; }
    public String getProviderReference() { return providerReference; }
    public PaymentStatus getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getProviderIdempotencyKey() { return providerIdempotencyKey; }
}
