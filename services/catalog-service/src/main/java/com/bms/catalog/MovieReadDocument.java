package com.bms.catalog;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDate;
import java.util.List;

@Document("movie_read")
public class MovieReadDocument {
    @Id private String id;
    @Indexed private String title;
    private String synopsis;
    private String language;
    private int durationMinutes;
    private List<String> genres;
    private String certificate;
    private String posterUrl;
    private LocalDate releaseDate;
    @Indexed private String status;
    public MovieReadDocument() {}
    public String getId(){return id;} public void setId(String v){id=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getSynopsis(){return synopsis;} public void setSynopsis(String v){synopsis=v;}
    public String getLanguage(){return language;} public void setLanguage(String v){language=v;}
    public int getDurationMinutes(){return durationMinutes;} public void setDurationMinutes(int v){durationMinutes=v;}
    public List<String> getGenres(){return genres;} public void setGenres(List<String> v){genres=v;}
    public String getCertificate(){return certificate;} public void setCertificate(String v){certificate=v;}
    public String getPosterUrl(){return posterUrl;} public void setPosterUrl(String v){posterUrl=v;}
    public LocalDate getReleaseDate(){return releaseDate;} public void setReleaseDate(LocalDate v){releaseDate=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
}
