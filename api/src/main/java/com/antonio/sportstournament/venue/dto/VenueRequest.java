package com.antonio.sportstournament.venue.dto;

import com.antonio.sportstournament.venue.SurfaceType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * JSON body of {@code POST /api/venues} and {@code PUT /api/venues/{id}}, e.g.
 * {@code {"teamId": 1, "venueName": "Falcons Arena", "location": "Koura", "capacity": 800, "surfaceType": "INDOOR"}}.
 *
 * @param teamId      the team that owns the venue (required; it cannot change on update)
 * @param venueName   required, at most 100 characters
 * @param location    required, at most 150 characters
 * @param capacity    required, between 1 and 100000 spectators
 * @param surfaceType required, INDOOR or OUTDOOR
 */
public record VenueRequest(
        @NotNull
        Long teamId,

        @NotBlank @Size(max = 100)
        String venueName,

        @NotBlank @Size(max = 150)
        String location,

        @NotNull @Min(1) @Max(100000)
        Integer capacity,

        @NotNull
        SurfaceType surfaceType
) {
}