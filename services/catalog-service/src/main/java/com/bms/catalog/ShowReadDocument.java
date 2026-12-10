package com.bms.catalog;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;

@Document("show_read")
@CompoundIndex(name="city_movie_start_idx", def="{'city':1,'movieId':1,'startsAt':1}")
public class ShowReadDocument {
    @Id private String id;
    private String movieId;
    private String theatreId;
    private String theatreName;
    private String city;
    private String screenName;
    private Instant startsAt;
    private Instant endsAt;
    private String format;
    private String language;
    private BigDecimal basePrice;
    private String status;
    public ShowReadDocument() {}
    public String getId(){return id;} public void setId(String v){id=v;}
    public String getMovieId(){return movieId;} public void setMovieId(String v){movieId=v;}
    public String getTheatreId(){return theatreId;} public void setTheatreId(String v){theatreId=v;}
    public String getTheatreName(){return theatreName;} public void setTheatreName(String v){theatreName=v;}
    public String getCity(){return city;} public void setCity(String v){city=v;}
    public String getScreenName(){return screenName;} public void setScreenName(String v){screenName=v;}
    public Instant getStartsAt(){return startsAt;} public void setStartsAt(Instant v){startsAt=v;}
    public Instant getEndsAt(){return endsAt;} public void setEndsAt(Instant v){endsAt=v;}
    public String getFormat(){return format;} public void setFormat(String v){format=v;}
    public String getLanguage(){return language;} public void setLanguage(String v){language=v;}
    public BigDecimal getBasePrice(){return basePrice;} public void setBasePrice(BigDecimal v){basePrice=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
}
