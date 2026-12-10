package com.bms.catalog;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Document("projection_inbox")
public class ProjectionInbox {
    @Id private String eventId;
    private String eventType;
    private Instant processedAt;
    public ProjectionInbox() {}
    public ProjectionInbox(String eventId,String eventType) {
        this.eventId=eventId; this.eventType=eventType; this.processedAt=Instant.now();
    }
    public String getEventId(){return eventId;}
    public String getEventType(){return eventType;}
    public Instant getProcessedAt(){return processedAt;}
}
