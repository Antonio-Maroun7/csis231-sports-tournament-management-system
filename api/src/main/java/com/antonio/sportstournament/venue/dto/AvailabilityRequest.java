package com.antonio.sportstournament.venue.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * JSON body of {@code POST /api/venues/{venueId}/availability} and {@code PUT /api/availability/{id}}, e.g.
 * {@code {"availableDate": "2026-12-20", "startTime": "17:00", "endTime": "22:00"}}.
 *
 * @param availableDate required, today or later
 * @param startTime     required
 * @param endTime       required, after startTime
 */
public record AvailabilityRequest(
        @NotNull
        LocalDate availableDate,

        @NotNull
        LocalTime startTime,

        @NotNull
        LocalTime endTime
) {
}