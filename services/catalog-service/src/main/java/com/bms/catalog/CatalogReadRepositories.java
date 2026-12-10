package com.bms.catalog;

import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

interface MovieReadRepository extends MongoRepository<MovieReadDocument, String> {
    List<MovieReadDocument> findByStatusOrderByReleaseDateDesc(String status);
}
interface ShowReadRepository extends MongoRepository<ShowReadDocument, String> {
    List<ShowReadDocument> findByMovieIdAndCityIgnoreCaseAndStatusAndStartsAtBetweenOrderByStartsAtAsc(
        String movieId, String city, String status, java.time.Instant from, java.time.Instant to);
    List<ShowReadDocument> findByCityIgnoreCaseAndStatusAndStartsAtBetweenOrderByStartsAtAsc(
        String city, String status, java.time.Instant from, java.time.Instant to);
}
