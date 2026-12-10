package com.bms.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.UUID;

@Service
public class CatalogCommandService {
    private final MovieWriteRepository movies;
    private final ShowWriteRepository shows;
    private final CatalogOutboxRepository outbox;
    private final ObjectMapper mapper;

    public CatalogCommandService(MovieWriteRepository movies, ShowWriteRepository shows,
            CatalogOutboxRepository outbox, ObjectMapper mapper) {
        this.movies=movies; this.shows=shows; this.outbox=outbox; this.mapper=mapper;
    }

    @Transactional
    public CatalogCommandResponse publishMovie(MovieCommand command) {
        MovieEntity movie=movies.saveAndFlush(new MovieEntity(command));
        outbox.save(event("Movie", movie.getId().toString(), "MoviePublished",
            Map.of("eventId", UUID.randomUUID(), "eventType", "MoviePublished",
                "movie", Map.of("id", movie.getId(), "title", movie.getTitle(),
                    "synopsis", movie.getSynopsis()==null ? "" : movie.getSynopsis(),
                    "language", movie.getLanguage(), "durationMinutes", movie.getDurationMinutes(),
                    "genres", movie.getGenres(), "certificate", movie.getCertificate()==null ? "" : movie.getCertificate(),
                    "posterUrl", movie.getPosterUrl()==null ? "" : movie.getPosterUrl(),
                    "releaseDate", movie.getReleaseDate()==null ? "" : movie.getReleaseDate().toString(),
                    "status", movie.getStatus()))));
        return new CatalogCommandResponse(movie.getId(), movie.getStatus(), "Movie accepted for projection");
    }

    @Transactional
    public CatalogCommandResponse publishShow(ShowCommand command) {
        if (!command.endsAt().isAfter(command.startsAt()))
            throw new IllegalArgumentException("Show end time must be after start time");
        if (!movies.existsById(command.movieId())) throw new IllegalArgumentException("Movie does not exist");
        ShowEntity show=shows.saveAndFlush(new ShowEntity(command));
        outbox.save(event("Show", show.getId().toString(), "ShowPublished",
            Map.of("eventId", UUID.randomUUID(), "eventType", "ShowPublished",
                "show", Map.ofEntries(
                    Map.entry("id", show.getId()), Map.entry("movieId", show.getMovieId()),
                    Map.entry("theatreId", show.getTheatreId()), Map.entry("theatreName", show.getTheatreName()),
                    Map.entry("city", show.getCity()), Map.entry("screenName", show.getScreenName()),
                    Map.entry("startsAt", show.getStartsAt().toString()), Map.entry("endsAt", show.getEndsAt().toString()),
                    Map.entry("format", show.getFormat()), Map.entry("language", show.getLanguage()),
                    Map.entry("basePrice", show.getBasePrice()), Map.entry("status", show.getStatus())))));
        return new CatalogCommandResponse(show.getId(), show.getStatus(), "Show accepted for projection");
    }

    private CatalogOutboxEvent event(String type, String id, String eventType, Object payload) {
        return new CatalogOutboxEvent(type, id, eventType, mapper.valueToTree(payload));
    }
}
