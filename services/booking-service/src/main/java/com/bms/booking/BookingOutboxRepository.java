package com.bms.booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface BookingOutboxRepository extends JpaRepository<BookingOutboxEvent, UUID> {}
