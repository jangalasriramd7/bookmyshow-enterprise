package com.bms.inventory;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "show_seat_inventory",
       uniqueConstraints = @UniqueConstraint(name = "uq_show_seat", columnNames = {"show_id", "seat_id"}))
public class SeatInventory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "show_id", nullable = false) private String showId;
    @Column(name = "seat_id", nullable = false) private Long seatId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private SeatStatus status;
    @Column(name = "hold_id") private UUID holdId;
    @Column(name = "held_by") private String heldBy;
    @Column(name = "lock_expires_at") private Instant lockExpiresAt;
    @Column(name = "booking_id") private UUID bookingId;
    @Version private Long version;

    protected SeatInventory() {}
    public SeatInventory(String showId, Long seatId) {
        this.showId = showId; this.seatId = seatId; this.status = SeatStatus.AVAILABLE;
    }
    public String getShowId() { return showId; }
    public Long getSeatId() { return seatId; }
    public SeatStatus getStatus() { return status; }
    public UUID getHoldId() { return holdId; }
    public String getHeldBy() { return heldBy; }
    public Instant getLockExpiresAt() { return lockExpiresAt; }
    public UUID getBookingId() { return bookingId; }
}
