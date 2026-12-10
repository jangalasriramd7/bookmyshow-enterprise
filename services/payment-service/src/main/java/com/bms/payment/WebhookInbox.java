package com.bms.payment;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="payment_webhook_inbox",
 uniqueConstraints=@UniqueConstraint(name="uq_provider_event", columnNames={"provider","provider_event_id"}))
public class WebhookInbox {
    @Id private UUID id;
    @Column(nullable=false) private String provider;
    @Column(name="provider_event_id", nullable=false) private String providerEventId;
    @Column(name="payment_id") private UUID paymentId;
    @Column(name="received_at", nullable=false) private Instant receivedAt;
    @Column(name="processed_at") private Instant processedAt;
    protected WebhookInbox() {}
    public WebhookInbox(String provider, String eventId, UUID paymentId) {
        this.id=UUID.randomUUID(); this.provider=provider; this.providerEventId=eventId;
        this.paymentId=paymentId; this.receivedAt=Instant.now();
    }
    public void processed() { this.processedAt=Instant.now(); }
}
