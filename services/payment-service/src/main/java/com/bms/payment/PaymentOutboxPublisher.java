package com.bms.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class PaymentOutboxPublisher {
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String,String> kafka;
    @Value("${app.kafka.payment-events-topic:payment.events}")
    private String topic;

    public PaymentOutboxPublisher(JdbcTemplate jdbc, KafkaTemplate<String,String> kafka) {
        this.jdbc=jdbc; this.kafka=kafka;
    }

    @Scheduled(fixedDelayString="${app.outbox.poll-ms:500}")
    public void publish() {
        List<Row> rows=jdbc.query("""
            UPDATE outbox_event
               SET claimed_until=now() + interval '30 seconds', attempts=attempts+1
             WHERE id IN (
               SELECT id FROM outbox_event
                WHERE published_at IS NULL
                  AND (claimed_until IS NULL OR claimed_until < now())
                ORDER BY occurred_at LIMIT 50 FOR UPDATE SKIP LOCKED
             )
            RETURNING id, aggregate_id, payload::text
            """, (rs,n)->new Row(rs.getObject("id",UUID.class),
                rs.getString("aggregate_id"),rs.getString("payload")));
        for (Row row: rows) {
            try {
                kafka.send(topic,row.aggregateId(),row.payload()).get();
                jdbc.update("UPDATE outbox_event SET published_at=?, claimed_until=NULL WHERE id=?",
                    Instant.now(),row.id());
            } catch (Exception ex) {
                jdbc.update("UPDATE outbox_event SET claimed_until=NULL WHERE id=?",row.id());
            }
        }
    }
    private record Row(UUID id,String aggregateId,String payload) {}
}
