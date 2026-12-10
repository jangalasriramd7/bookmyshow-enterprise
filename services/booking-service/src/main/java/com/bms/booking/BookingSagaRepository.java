package com.bms.booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;
public interface BookingSagaRepository extends JpaRepository<BookingSaga, UUID> {
    Optional<BookingSaga> findByBookingId(UUID bookingId);
}
