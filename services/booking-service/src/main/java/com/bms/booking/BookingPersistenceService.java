package com.bms.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.UUID;

@Service
public class BookingPersistenceService {
    private final BookingRepository bookings;
    private final BookingSagaRepository sagas;
    private final BookingOutboxRepository outbox;
    private final ObjectMapper mapper;

    public BookingPersistenceService(BookingRepository bookings, BookingSagaRepository sagas,
            BookingOutboxRepository outbox, ObjectMapper mapper) {
        this.bookings=bookings; this.sagas=sagas; this.outbox=outbox; this.mapper=mapper;
    }

    @Transactional
    public BookingSaga persistPending(Booking booking) {
        Booking saved=bookings.saveAndFlush(booking);
        BookingSaga saga=new BookingSaga(saved.getId());
        sagas.saveAndFlush(saga);
        outbox.save(new BookingOutboxEvent("Booking", saved.getId().toString(),
            "BookingPaymentPending", mapper.valueToTree(Map.of(
                "eventId", UUID.randomUUID(), "bookingId", saved.getId(),
                "customerId", saved.getCustomerId(), "showId", saved.getShowId(),
                "seatIds", saved.getSeatIds(), "amount", saved.getTotalAmount(),
                "currency", saved.getCurrency()))));
        return saga;
    }
}
