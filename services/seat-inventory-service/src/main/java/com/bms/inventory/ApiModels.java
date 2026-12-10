package com.bms.inventory;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

record HoldRequest(@NotNull String showId, @NotEmpty List<@NotNull Long> seatIds,
                   @NotBlank String userId, @Min(30) @Max(600) int holdSeconds) {}
record ConfirmRequest(@NotBlank String userId, @NotNull UUID bookingId) {}
record HoldResponse(UUID holdId, String showId, List<Long> seatIds, Instant expiresAt, String status) {}
record SeatView(Long seatId, String status, Instant expiresAt) {}
record SeedRequest(@NotEmpty List<@NotNull Long> seatIds) {}
