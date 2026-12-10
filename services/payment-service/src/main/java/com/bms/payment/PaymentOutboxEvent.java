package com.bms.payment;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="outbox_event")
public class PaymentOutboxEvent {
    @Id private UUID id;
    @Column(name="aggregate_type", nullable=false) private String aggregateType;
    @Column(name="aggregate_id", nullable=false) private String aggregateId;
    @Column(name="event_type", nullable=false) private String eventType;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition="jsonb", nullable=false) private JsonNode payload;
    @Column(name="occurred_at", nullable=false) private Instant occurredAt;
    @Column(name="published_at") private Instant publishedAt;
    @Column(name="claimed_until") private Instant claimedUntil;
    private int attempts;
    protected PaymentOutboxEvent() {}
    public PaymentOutboxEvent(String aggregateType, String aggregateId, String eventType, JsonNode payload) {
        this.id=UUID.randomUUID(); this.aggregateType=aggregateType; this.aggregateId=aggregateId;
        this.eventType=eventType; this.payload=payload; this.occurredAt=Instant.now();
    }
}
