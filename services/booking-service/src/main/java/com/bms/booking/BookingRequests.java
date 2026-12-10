package com.bms.booking;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

record CreateBookingRequest(String customerId, @NotNull String showId,
    @NotEmpty List<@NotNull Long> seatIds, @NotNull @DecimalMin("0.01") BigDecimal totalAmount,
    @NotBlank @Pattern(regexp="[A-Z]{3}") String currency) {}
record PaymentOutcomeRequest(@NotBlank String eventId, @NotBlank String outcome,
    String providerReference, String reason) {}
record BookingResponse(UUID bookingId, String status, UUID holdId, List<Long> seatIds,
    BigDecimal totalAmount, String currency, String sagaStep) {}
record SeatHoldRequest(String showId, List<Long> seatIds, String userId, int holdSeconds) {}
record SeatHoldResponse(UUID holdId, String showId, List<Long> seatIds, String status) {}
record SeatConfirmRequest(String userId, UUID bookingId) {}


// controllers -> service -> DB -> committing the data, deleting the data -> getting the data
