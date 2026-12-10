package com.bms.booking;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="booking_saga")
public class BookingSaga {
    @Id private UUID id;
    @Column(name="booking_id", nullable=false, unique=true) private UUID bookingId;
    @Column(name="payment_reference") private String paymentReference;
    @Column(name="current_step", nullable=false) private String currentStep;
    @Column(name="last_error") private String lastError;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;

    protected BookingSaga() {}
    public BookingSaga(UUID bookingId) {
        this.id=UUID.randomUUID(); this.bookingId=bookingId;
        this.currentStep="SEATS_HELD"; this.createdAt=Instant.now(); this.updatedAt=this.createdAt;
    }
    public void step(String value) { this.currentStep=value; this.updatedAt=Instant.now(); }
    public void paymentReference(String value) { this.paymentReference=value; this.updatedAt=Instant.now(); }
    public void fail(String error) { this.lastError=error; this.currentStep="COMPENSATION_REQUIRED"; this.updatedAt=Instant.now(); }
    public UUID getBookingId() { return bookingId; }
    public String getCurrentStep() { return currentStep; }
}
