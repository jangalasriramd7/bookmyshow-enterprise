package com.bms.booking;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.*;

@Service
public class BookingSagaService {
    private final BookingRepository bookings;
    private final BookingSagaRepository sagas;
    private final BookingPersistenceService persistence;
    private final BookingLifecycleService lifecycle;
    private final RestClient inventoryClient;
    private final String internalApiKey;

    public BookingSagaService(BookingRepository bookings, BookingSagaRepository sagas,
            BookingPersistenceService persistence, BookingLifecycleService lifecycle,
            RestClient.Builder builder,
            @Value("${services.seat-inventory.base-url:http://localhost:8081}") String inventoryUrl,
            @Value("${app.security.internal-api-key}") String internalApiKey) {
        this.bookings=bookings; this.sagas=sagas; this.persistence=persistence; this.lifecycle=lifecycle;
        this.inventoryClient=builder.baseUrl(inventoryUrl).build();
        this.internalApiKey=internalApiKey;
    }

    public BookingResponse create(CreateBookingRequest request) {
        List<Long> seats=request.seatIds().stream().distinct().sorted().toList();
        if (seats.size()!=request.seatIds().size())
            throw new IllegalArgumentException("Duplicate seat IDs are not allowed");

        String bearer = currentBearerToken();
        SeatHoldResponse hold=inventoryClient.post().uri("/api/v1/seat-holds")
            .headers(headers -> headers.setBearerAuth(bearer))
            .contentType(MediaType.APPLICATION_JSON)
            .body(new SeatHoldRequest(request.showId(), seats, request.customerId(), 300))
            .retrieve().body(SeatHoldResponse.class);
        if (hold==null || hold.holdId()==null) throw new IllegalStateException("Inventory did not return a hold");

        UUID bookingId=UUID.randomUUID();
        try {
            Booking booking=new Booking(bookingId, request.customerId(), request.showId(),
                seats.toArray(Long[]::new), hold.holdId(), request.totalAmount(), request.currency());
            BookingSaga saga=persistence.persistPending(booking);
            return response(booking, saga);
        } catch (RuntimeException ex) {
            try {
                inventoryClient.delete().uri(uri -> uri.path("/api/v1/internal/seat-holds/{holdId}")
                    .queryParam("userId", request.customerId()).build(hold.holdId()))
                    .header("X-Internal-Api-Key", internalApiKey)
                    .retrieve().toBodilessEntity();
            } catch (RuntimeException compensationError) { ex.addSuppressed(compensationError); }
            throw ex;
        }
    }

    public BookingResponse handlePaymentOutcome(UUID bookingId, PaymentOutcomeRequest outcome) {
        Booking booking=bookings.findById(bookingId)
            .orElseThrow(() -> new NoSuchElementException("Booking not found"));
        BookingSaga saga=sagas.findByBookingId(bookingId).orElseThrow();
        if (booking.getStatus()!=BookingStatus.PENDING_PAYMENT) return response(booking, saga);

        if ("SUCCEEDED".equalsIgnoreCase(outcome.outcome())) {
            saga.step("PAYMENT_SUCCEEDED");
            sagas.saveAndFlush(saga);
            inventoryClient.post().uri("/api/v1/internal/seat-holds/{holdId}/confirm", booking.getHoldId())
                .header("X-Internal-Api-Key", internalApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new SeatConfirmRequest(booking.getCustomerId(), bookingId))
                .retrieve().toBodilessEntity();

            lifecycle.confirm(bookingId);
        } else if ("FAILED".equalsIgnoreCase(outcome.outcome())) {
            saga.step("PAYMENT_FAILED_COMPENSATING");
            sagas.saveAndFlush(saga);
            inventoryClient.delete().uri(uri -> uri.path("/api/v1/internal/seat-holds/{holdId}")
                .queryParam("userId", booking.getCustomerId()).build(booking.getHoldId()))
                .header("X-Internal-Api-Key", internalApiKey)
                .retrieve().toBodilessEntity();
            lifecycle.cancel(bookingId, Optional.ofNullable(outcome.reason()).orElse("PAYMENT_FAILED"));
        } else {
            throw new IllegalArgumentException("outcome must be SUCCEEDED or FAILED");
        }
        Booking updated=bookings.findById(bookingId).orElseThrow();
        BookingSaga updatedSaga=sagas.findByBookingId(bookingId).orElseThrow();
        return response(updated, updatedSaga);
    }

    private String currentBearerToken() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder
            .getContext().getAuthentication();
        if (authentication instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwt) {
            return jwt.getToken().getTokenValue();
        }
        throw new IllegalStateException("Authenticated customer JWT is required to create a booking");
    }

    private BookingResponse response(Booking booking, BookingSaga saga) {
        return new BookingResponse(booking.getId(), booking.getStatus().name(), booking.getHoldId(),
            Arrays.asList(booking.getSeatIds()), booking.getTotalAmount(), booking.getCurrency(), saga.getCurrentStep());
    }
}
