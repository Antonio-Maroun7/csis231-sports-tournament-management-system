package com.antonio.sportstournamentclient.venue.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * JSON body of {@code POST /api/venues/{venueId}/availability} and {@code PUT /api/availability/{id}}.
 *
 * @param availableDate the date (today or later)
 * @param startTime     when the window starts
 * @param endTime       when the window ends (after startTime)
 */
public record AvailabilityRequest(LocalDate availableDate, LocalTime startTime, LocalTime endTime) {
}
