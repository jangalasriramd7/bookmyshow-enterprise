package com.bms.catalog;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="catalog_show")
public class ShowEntity {
    @Id private UUID id;
    @Column(name="movie_id", nullable=false) private UUID movieId;
    @Column(name="theatre_id", nullable=false) private String theatreId;
    @Column(name="theatre_name", nullable=false) private String theatreName;
    @Column(nullable=false) private String city;
    @Column(name="screen_name", nullable=false) private String screenName;
    @Column(name="starts_at", nullable=false) private Instant startsAt;
    @Column(name="ends_at", nullable=false) private Instant endsAt;
    @Column(nullable=false) private String format;
    @Column(nullable=false) private String language;
    @Column(name="base_price", nullable=false) private BigDecimal basePrice;
    @Column(nullable=false) private String status;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected ShowEntity() {}
    public ShowEntity(ShowCommand c) {
        id=UUID.randomUUID(); movieId=c.movieId(); theatreId=c.theatreId(); theatreName=c.theatreName();
        city=c.city().trim(); screenName=c.screenName(); startsAt=c.startsAt(); endsAt=c.endsAt();
        format=c.format(); language=c.language(); basePrice=c.basePrice(); status="PUBLISHED";
        createdAt=Instant.now(); updatedAt=createdAt;
    }
    public UUID getId(){return id;} public UUID getMovieId(){return movieId;}
    public String getTheatreId(){return theatreId;} public String getTheatreName(){return theatreName;}
    public String getCity(){return city;} public String getScreenName(){return screenName;}
    public Instant getStartsAt(){return startsAt;} public Instant getEndsAt(){return endsAt;}
    public String getFormat(){return format;} public String getLanguage(){return language;}
    public BigDecimal getBasePrice(){return basePrice;} public String getStatus(){return status;}
}
