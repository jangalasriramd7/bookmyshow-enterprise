package com.bms.booking;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {
    private final BookingSagaService service;
    public BookingController(BookingSagaService service) { this.service=service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody CreateBookingRequest request,
                                  org.springframework.security.core.Authentication authentication) {
        return service.create(new CreateBookingRequest(authentication.getName(), request.showId(),
            request.seatIds(), request.totalAmount(), request.currency()));
    }

    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{bookingId}/payment-outcome")
    public BookingResponse paymentOutcome(@PathVariable UUID bookingId,
                                          @Valid @RequestBody PaymentOutcomeRequest request) {
        return service.handlePaymentOutcome(bookingId, request);
    }
}

