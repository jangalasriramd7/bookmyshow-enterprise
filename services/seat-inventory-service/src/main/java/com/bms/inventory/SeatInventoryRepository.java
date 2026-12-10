package com.bms.inventory;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.*;

public interface SeatInventoryRepository extends JpaRepository<SeatInventory, Long> {
    List<SeatInventory> findByShowIdOrderBySeatId(String showId);
    boolean existsByShowIdAndSeatId(String showId, Long seatId);
    Optional<SeatInventory> findByHoldId(UUID holdId);
    boolean existsByBookingIdAndStatus(UUID bookingId, SeatStatus status);

    @Modifying
    @Query(value = """
        UPDATE show_seat_inventory
           SET status = 'HELD', hold_id = :holdId, held_by = :userId,
               lock_expires_at = :expiresAt, version = version + 1, updated_at = now()
         WHERE show_id = :showId AND seat_id = :seatId
           AND (status = 'AVAILABLE' OR (status = 'HELD' AND lock_expires_at < :now))
        """, nativeQuery = true)
    int tryHold(@Param("showId") String showId, @Param("seatId") Long seatId,
                @Param("holdId") UUID holdId, @Param("userId") String userId,
                @Param("expiresAt") Instant expiresAt, @Param("now") Instant now);

    @Modifying
    @Query(value = """
        UPDATE show_seat_inventory
           SET status = 'BOOKED', booking_id = :bookingId, hold_id = NULL,
               held_by = NULL, lock_expires_at = NULL, version = version + 1, updated_at = now()
         WHERE hold_id = :holdId AND held_by = :userId
           AND status = 'HELD' AND lock_expires_at > :now
        """, nativeQuery = true)
    int confirmHold(@Param("holdId") UUID holdId, @Param("userId") String userId,
                    @Param("bookingId") UUID bookingId, @Param("now") Instant now);

    @Modifying
    @Query(value = """
        UPDATE show_seat_inventory
           SET status = 'AVAILABLE', hold_id = NULL, held_by = NULL,
               lock_expires_at = NULL, version = version + 1, updated_at = now()
         WHERE hold_id = :holdId AND held_by = :userId AND status = 'HELD'
        """, nativeQuery = true)
    int releaseHold(@Param("holdId") UUID holdId, @Param("userId") String userId);
}
