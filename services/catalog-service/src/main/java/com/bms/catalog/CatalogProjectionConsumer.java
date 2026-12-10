package com.bms.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.cache.CacheManager;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Component
public class CatalogProjectionConsumer {
    private final MovieReadRepository movies;
    private final ShowReadRepository shows;
    private final ObjectMapper mapper;
    private final CacheManager caches;
    private final ProjectionInboxRepository inbox;

    public CatalogProjectionConsumer(MovieReadRepository movies, ShowReadRepository shows,
            ObjectMapper mapper, CacheManager caches, ProjectionInboxRepository inbox) {
        this.movies=movies; this.shows=shows; this.mapper=mapper; this.caches=caches; this.inbox=inbox;
    }

    @RetryableTopic(attempts="5", backoff=@Backoff(delay=1000,multiplier=2,maxDelay=30000),
                    dltTopicSuffix=".DLT")
    @KafkaListener(topics="${app.kafka.catalog-events-topic:catalog.events}",
                   groupId="${spring.kafka.consumer.group-id:catalog-projections}")
    public void project(String rawEvent) throws Exception {
        JsonNode root=mapper.readTree(rawEvent);
        String eventId=root.path("eventId").asText();
        String eventType=root.path("eventType").asText();
        if (eventId.isBlank()) throw new IllegalArgumentException("eventId is required");
        if (inbox.existsById(eventId)) return;
        if ("MoviePublished".equals(eventType)) {
            JsonNode m=root.path("movie");
            MovieReadDocument doc=new MovieReadDocument();
            doc.setId(m.path("id").asText());
            doc.setTitle(m.path("title").asText());
            doc.setSynopsis(m.path("synopsis").asText());
            doc.setLanguage(m.path("language").asText());
            doc.setDurationMinutes(m.path("durationMinutes").asInt());
            List<String> genres=new ArrayList<>();
            m.path("genres").forEach(g->genres.add(g.asText()));
            doc.setGenres(genres);
            doc.setCertificate(m.path("certificate").asText());
            doc.setPosterUrl(m.path("posterUrl").asText());
            String release=m.path("releaseDate").asText();
            doc.setReleaseDate(release.isBlank()?null:LocalDate.parse(release));
            doc.setStatus(m.path("status").asText());
            movies.save(doc); // deterministic Mongo _id makes projection writes idempotent
            markProcessed(eventId,eventType);
            evict("movies","movie-search","movie");
        } else if ("ShowPublished".equals(eventType)) {
            JsonNode s=root.path("show");
            ShowReadDocument doc=new ShowReadDocument();
            doc.setId(s.path("id").asText());
            doc.setMovieId(s.path("movieId").asText());
            doc.setTheatreId(s.path("theatreId").asText());
            doc.setTheatreName(s.path("theatreName").asText());
            doc.setCity(s.path("city").asText());
            doc.setScreenName(s.path("screenName").asText());
            doc.setStartsAt(Instant.parse(s.path("startsAt").asText()));
            doc.setEndsAt(Instant.parse(s.path("endsAt").asText()));
            doc.setFormat(s.path("format").asText());
            doc.setLanguage(s.path("language").asText());
            doc.setBasePrice(new BigDecimal(s.path("basePrice").asText()));
            doc.setStatus(s.path("status").asText());
            shows.save(doc);
            markProcessed(eventId,eventType);
            evict("shows","city-shows");
        } else {
            throw new IllegalArgumentException("Unsupported catalog event type: "+eventType);
        }
    }

    private void markProcessed(String eventId,String eventType) {
        try { inbox.save(new ProjectionInbox(eventId,eventType)); }
        catch (DuplicateKeyException ignored) { /* another consumer already recorded this idempotent projection */ }
    }

    @DltHandler
    public void deadLetter(String rawEvent) {
        // The DLT is durable evidence for operations to inspect and replay after fixing the cause.
        // Alerting/automated replay is wired in the production operations phase.
    }

    private void evict(String... names) {
        for (String name:names) {
            var cache=caches.getCache(name);
            if (cache!=null) cache.clear();
        }
    }
}
