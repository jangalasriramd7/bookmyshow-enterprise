package com.bms.payment;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.UUID;

public interface WebhookInboxRepository extends JpaRepository<WebhookInbox, UUID> {
    @Modifying
    @Query(value="""
        INSERT INTO payment_webhook_inbox(id, provider, provider_event_id, payment_id, received_at)
        VALUES (:id, :provider, :eventId, :paymentId, now())
        ON CONFLICT (provider, provider_event_id) DO NOTHING
        """, nativeQuery=true)
    int claim(@Param("id") UUID id, @Param("provider") String provider,
              @Param("eventId") String eventId, @Param("paymentId") UUID paymentId);

    @Modifying
    @Query(value="UPDATE payment_webhook_inbox SET processed_at=now() WHERE provider=:provider AND provider_event_id=:eventId",
           nativeQuery=true)
    int markProcessed(@Param("provider") String provider, @Param("eventId") String eventId);
}
