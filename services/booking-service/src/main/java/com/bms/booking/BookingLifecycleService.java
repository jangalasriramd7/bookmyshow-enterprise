package com.bms.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.UUID;

@Service
public class BookingLifecycleService {
    private final BookingRepository bookings;
    private final BookingSagaRepository sagas;
    private final BookingOutboxRepository outbox;
    private final ObjectMapper mapper;

    public BookingLifecycleService(BookingRepository bookings, BookingSagaRepository sagas,
            BookingOutboxRepository outbox, ObjectMapper mapper) {
        this.bookings=bookings; this.sagas=sagas; this.outbox=outbox; this.mapper=mapper;
    }

    @Transactional
    public void confirm(UUID bookingId) {
        Booking booking=bookings.findById(bookingId).orElseThrow();
        BookingSaga saga=sagas.findByBookingId(bookingId).orElseThrow();
        if (booking.getStatus()==BookingStatus.CONFIRMED) return;
        if (booking.getStatus()!=BookingStatus.PENDING_PAYMENT)
            throw new IllegalStateException("Booking is not pending payment");
        booking.confirm();
        saga.step("BOOKING_CONFIRMED");
        outbox.save(new BookingOutboxEvent("Booking", bookingId.toString(), "BookingConfirmed",
            mapper.valueToTree(Map.of("eventId", UUID.randomUUID(), "bookingId", bookingId,
                "customerId", booking.getCustomerId(), "showId", booking.getShowId(),
                "seatIds", booking.getSeatIds()))));
    }

    @Transactional
    public void cancel(UUID bookingId, String reason) {
        Booking booking=bookings.findById(bookingId).orElseThrow();
        BookingSaga saga=sagas.findByBookingId(bookingId).orElseThrow();
        if (booking.getStatus()==BookingStatus.CANCELLED) return;
        if (booking.getStatus()==BookingStatus.CONFIRMED)
            throw new IllegalStateException("A confirmed booking requires refund compensation, not cancellation");
        booking.cancel();
        saga.step("BOOKING_CANCELLED");
        outbox.save(new BookingOutboxEvent("Booking", bookingId.toString(), "BookingCancelled",
            mapper.valueToTree(Map.of("eventId", UUID.randomUUID(), "bookingId", bookingId,
                "reason", reason==null ? "PAYMENT_FAILED" : reason))));
    }
}
