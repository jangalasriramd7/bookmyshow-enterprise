package com.bms.booking;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "booking")
public class Booking {
    @Id private UUID id;
    @Column(name="customer_id", nullable=false) private String customerId;
    @Column(name="show_id", nullable=false) private String showId;
    @Column(name="seat_ids", nullable=false, columnDefinition="bigint[]") private Long[] seatIds;
    @Column(name="hold_id", nullable=false) private UUID holdId;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private BookingStatus status;
    @Column(name="total_amount", nullable=false) private BigDecimal totalAmount;
    @Column(nullable=false, length=3) private String currency;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;

    protected Booking() {}
    public Booking(UUID id, String customerId, String showId, Long[] seatIds, UUID holdId,
                   BigDecimal totalAmount, String currency) {
        this.id=id; this.customerId=customerId; this.showId=showId; this.seatIds=seatIds;
        this.holdId=holdId; this.totalAmount=totalAmount; this.currency=currency;
        this.status=BookingStatus.PENDING_PAYMENT; this.createdAt=Instant.now(); this.updatedAt=this.createdAt;
    }
    public void confirm() { this.status=BookingStatus.CONFIRMED; this.updatedAt=Instant.now(); }
    public void cancel() { this.status=BookingStatus.CANCELLED; this.updatedAt=Instant.now(); }
    public UUID getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getShowId() { return showId; }
    public Long[] getSeatIds() { return seatIds; }
    public UUID getHoldId() { return holdId; }
    public BookingStatus getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCurrency() { return currency; }
}
