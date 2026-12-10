package com.bms.payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface PaymentOutboxRepository extends JpaRepository<PaymentOutboxEvent, UUID> {}
