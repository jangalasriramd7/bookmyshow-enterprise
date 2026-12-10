package com.bms.inventory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class OutboxPublisher {
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;
    @Value("${app.kafka.seat-events-topic:seat-inventory.events}")
    private String topic;

    public OutboxPublisher(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka) {
        this.jdbc = jdbc; this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:500}")
    public void publishBatch() {
        // One atomic UPDATE claims rows for this relay instance. A crashed relay's lease expires.
        List<OutboxRow> rows = jdbc.query("""
            UPDATE outbox_event
               SET claimed_until = now() + interval '30 seconds',
                   attempts = attempts + 1
             WHERE id IN (
                 SELECT id FROM outbox_event
                  WHERE published_at IS NULL
                    AND (claimed_until IS NULL OR claimed_until < now())
                  ORDER BY occurred_at
                  LIMIT 50
                  FOR UPDATE SKIP LOCKED
             )
            RETURNING id, aggregate_id, event_type, payload::text
            """, (rs, n) -> new OutboxRow(
                rs.getObject("id", UUID.class), rs.getString("aggregate_id"),
                rs.getString("event_type"), rs.getString("payload")));

        for (OutboxRow row : rows) {
            try {
                // A crash after Kafka ack but before DB mark can duplicate delivery.
                // The immutable eventId in payload is the consumer deduplication key.
                kafka.send(topic, row.aggregateId(), row.payload()).get();
                jdbc.update("UPDATE outbox_event SET published_at = ?, claimed_until = NULL WHERE id = ?",
                        Instant.now(), row.id());
            } catch (Exception ex) {
                jdbc.update("UPDATE outbox_event SET claimed_until = NULL WHERE id = ?", row.id());
            }
        }
    }
    private record OutboxRow(UUID id, String aggregateId, String eventType, String payload) {}
}
