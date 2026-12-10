package com.bms.catalog;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.UUID;

record MovieCommand(@NotBlank @Size(max=220) String title, String synopsis,
    @NotBlank String language, @Min(1) @Max(600) int durationMinutes,
    @NotEmpty List<@NotBlank String> genres, String certificate, String posterUrl, LocalDate releaseDate) {}

record ShowCommand(@NotNull UUID movieId, @NotBlank String theatreId,
    @NotBlank String theatreName, @NotBlank String city, @NotBlank String screenName,
    @NotNull Instant startsAt, @NotNull Instant endsAt, @NotBlank String format,
    @NotBlank String language, @NotNull @DecimalMin("0.00") BigDecimal basePrice) {}

record CatalogCommandResponse(UUID id, String status, String message) {}
