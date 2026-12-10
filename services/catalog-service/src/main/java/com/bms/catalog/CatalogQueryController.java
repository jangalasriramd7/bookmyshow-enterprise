package com.bms.catalog;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogQueryController {
    private final CatalogQueryService queries;
    public CatalogQueryController(CatalogQueryService queries) { this.queries=queries; }

    @GetMapping("/movies")
    public List<MovieReadDocument> movies(@RequestParam(required=false) String q) {
        return q==null || q.isBlank() ? queries.movies() : queries.searchMovies(q);
    }
    @GetMapping("/movies/{movieId}")
    public MovieReadDocument movie(@PathVariable String movieId) { return queries.movie(movieId); }

    @GetMapping("/movies/{movieId}/shows")
    public List<ShowReadDocument> shows(@PathVariable String movieId, @RequestParam String city,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date) {
        return queries.shows(movieId,city,date);
    }

    @GetMapping("/shows")
    public List<ShowReadDocument> showsByCity(@RequestParam String city,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date) {
        return queries.showsByCity(city,date);
    }
}
