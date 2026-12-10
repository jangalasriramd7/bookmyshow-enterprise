package com.bms.catalog;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class CatalogQueryService {
    private final MovieReadRepository movies;
    private final ShowReadRepository shows;
    private final MongoTemplate mongo;

    public CatalogQueryService(MovieReadRepository movies, ShowReadRepository shows, MongoTemplate mongo) {
        this.movies=movies; this.shows=shows; this.mongo=mongo;
    }

    @Cacheable(cacheNames="movies", key="'published'")
    public List<MovieReadDocument> movies() {
        return movies.findByStatusOrderByReleaseDateDesc("PUBLISHED");
    }

    @Cacheable(cacheNames="movie-search", key="#query.toLowerCase()")
    public List<MovieReadDocument> searchMovies(String query) {
        String safe=Pattern.quote(query.trim());
        Query q=new Query(Criteria.where("status").is("PUBLISHED")
            .and("title").regex(".*"+safe+".*","i"))
            .with(Sort.by(Sort.Direction.DESC,"releaseDate")).limit(50);
        return mongo.find(q,MovieReadDocument.class);
    }

    @Cacheable(cacheNames="movie", key="#movieId")
    public MovieReadDocument movie(String movieId) {
        return movies.findById(movieId).filter(m->"PUBLISHED".equals(m.getStatus()))
            .orElseThrow(()->new CatalogNotFoundException("Movie not found"));
    }

    @Cacheable(cacheNames="shows", key="#movieId + ':' + #city.toLowerCase() + ':' + #date")
    public List<ShowReadDocument> shows(String movieId,String city,LocalDate date) {
        Instant from=date.atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant();
        Instant to=date.plusDays(1).atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant();
        Query q=new Query(Criteria.where("movieId").is(movieId).and("city").regex("^"+Pattern.quote(city)+"$","i")
            .and("status").is("PUBLISHED").and("startsAt").gte(from).lt(to))
            .with(Sort.by(Sort.Direction.ASC,"startsAt")).limit(200);
        return mongo.find(q,ShowReadDocument.class);
    }

    @Cacheable(cacheNames="city-shows", key="#city.toLowerCase() + ':' + #date")
    public List<ShowReadDocument> showsByCity(String city,LocalDate date) {
        Instant from=date.atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant();
        Instant to=date.plusDays(1).atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant();
        Query q=new Query(Criteria.where("city").regex("^"+Pattern.quote(city)+"$","i")
            .and("status").is("PUBLISHED").and("startsAt").gte(from).lt(to))
            .with(Sort.by(Sort.Direction.ASC,"startsAt")).limit(200);
        return mongo.find(q,ShowReadDocument.class);
    }
}
