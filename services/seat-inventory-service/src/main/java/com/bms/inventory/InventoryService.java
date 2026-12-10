package com.bms.inventory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
public class InventoryService {
    private final SeatInventoryRepository inventory;
    private final OutboxRepository outbox;
    private final ObjectMapper mapper;

    public InventoryService(SeatInventoryRepository inventory, OutboxRepository outbox, ObjectMapper mapper) {
        this.inventory = inventory; this.outbox = outbox; this.mapper = mapper;
    }

    @Transactional
    public void seed(String showId, List<Long> seatIds) {
        for (Long seatId : seatIds.stream().distinct().sorted().toList()) {
            if (!inventory.existsByShowIdAndSeatId(showId, seatId)) {
                // The database uniqueness constraint makes repeated seed calls safe.
                inventory.save(new SeatInventory(showId, seatId));
            }
        }
    }

    @Transactional
    public HoldResponse hold(HoldRequest request) {
        List<Long> seats = request.seatIds().stream().distinct().sorted().toList();
        if (seats.size() != request.seatIds().size()) throw new IllegalArgumentException("Duplicate seat IDs are not allowed");
        UUID holdId = UUID.randomUUID();
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(request.holdSeconds());

        for (Long seatId : seats) {
            int changed = inventory.tryHold(request.showId(), seatId, holdId, request.userId(), expiry, now);
            if (changed != 1) throw new SeatUnavailableException("Seat " + seatId + " is unavailable");
        }
        saveEvent("SeatHold", holdId.toString(), "SeatsHeld",
                Map.of("eventId", UUID.randomUUID(), "holdId", holdId, "showId", request.showId(),
                       "seatIds", seats, "userId", request.userId(), "expiresAt", expiry));
        return new HoldResponse(holdId, request.showId(), seats, expiry, "HELD");
    }

    @Transactional
    public void confirm(UUID holdId, ConfirmRequest request) {
        int changed = inventory.confirmHold(holdId, request.userId(), request.bookingId(), Instant.now());
        if (changed == 0) throw new HoldExpiredException("Hold does not exist, is expired, or is not owned by this user");
        saveEvent("SeatHold", holdId.toString(), "SeatsConfirmed",
                Map.of("eventId", UUID.randomUUID(), "holdId", holdId, "bookingId", request.bookingId()));
    }

    @Transactional
    public void release(UUID holdId, String userId) {
        int changed = inventory.releaseHold(holdId, userId);
        if (changed > 0) saveEvent("SeatHold", holdId.toString(), "SeatsReleased",
                Map.of("eventId", UUID.randomUUID(), "holdId", holdId, "userId", userId));
    }

    @Transactional(readOnly = true)
    public List<SeatView> list(String showId) {
        Instant now = Instant.now();
        return inventory.findByShowIdOrderBySeatId(showId).stream()
                .map(s -> {
                    boolean expired = s.getStatus() == SeatStatus.HELD
                            && s.getLockExpiresAt() != null && !s.getLockExpiresAt().isAfter(now);
                    return new SeatView(s.getSeatId(), expired ? SeatStatus.AVAILABLE.name() : s.getStatus().name(),
                            expired ? null : s.getLockExpiresAt());
                })
                .toList();
    }

    private void saveEvent(String aggregateType, String aggregateId, String type, Object event) {
        outbox.save(new OutboxEvent(aggregateType, aggregateId, type, mapper.valueToTree(event)));
    }
}
