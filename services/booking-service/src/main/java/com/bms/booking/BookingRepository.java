package com.bms.booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;
public interface BookingRepository extends JpaRepository<Booking, UUID> {}
