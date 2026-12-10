package com.bms.booking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class PaymentEventConsumer {
    private final BookingSagaService saga;
    private final ObjectMapper mapper;
    public PaymentEventConsumer(BookingSagaService saga, ObjectMapper mapper) {
        this.saga=saga; this.mapper=mapper;
    }

    @KafkaListener(topics="${app.kafka.payment-events-topic:payment.events}",
                   groupId="${spring.kafka.consumer.group-id:booking-payment-events}")
    public void onPaymentEvent(String payload) throws Exception {
        JsonNode event=mapper.readTree(payload);
        UUID bookingId=UUID.fromString(event.path("bookingId").asText());
        String status=event.path("status").asText();
        if ("CAPTURED".equals(status)) {
            saga.handlePaymentOutcome(bookingId,
                new PaymentOutcomeRequest(event.path("eventId").asText(),"SUCCEEDED",
                    event.path("providerReference").asText(),""));
        } else if ("FAILED".equals(status)) {
            saga.handlePaymentOutcome(bookingId,
                new PaymentOutcomeRequest(event.path("eventId").asText(),"FAILED",
                    event.path("providerReference").asText(),event.path("failureCode").asText()));
        }
    }
}
