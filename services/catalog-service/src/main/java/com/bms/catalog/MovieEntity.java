package com.bms.catalog;

import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name="catalog_movie")
public class MovieEntity {
    @Id private UUID id;
    @Column(nullable=false) private String title;
    private String synopsis;
    @Column(nullable=false) private String language;
    @Column(name="duration_minutes", nullable=false) private int durationMinutes;
    @Column(nullable=false, columnDefinition="text[]") private String[] genres;
    private String certificate;
    @Column(name="poster_url") private String posterUrl;
    @Column(name="release_date") private LocalDate releaseDate;
    @Column(nullable=false) private String status;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected MovieEntity() {}
    public MovieEntity(MovieCommand c) {
        id=UUID.randomUUID(); title=c.title().trim(); synopsis=c.synopsis(); language=c.language();
        durationMinutes=c.durationMinutes(); genres=c.genres().toArray(String[]::new);
        certificate=c.certificate(); posterUrl=c.posterUrl(); releaseDate=c.releaseDate();
        status="PUBLISHED"; createdAt=Instant.now(); updatedAt=createdAt;
    }
    public UUID getId(){return id;} public String getTitle(){return title;}
    public String getSynopsis(){return synopsis;} public String getLanguage(){return language;}
    public int getDurationMinutes(){return durationMinutes;} public String[] getGenres(){return genres;}
    public String getCertificate(){return certificate;} public String getPosterUrl(){return posterUrl;}
    public LocalDate getReleaseDate(){return releaseDate;} public String getStatus(){return status;}
}
