package com.antonio.sportstournament.venue.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * JSON returned for one availability window of a venue.
 *
 * @param id            the window id
 * @param venueId       the venue's id
 * @param venueName     the venue's name
 * @param availableDate the date
 * @param startTime     when the window starts
 * @param endTime       when the window ends
 */
public record AvailabilityResponse(
        Long id,
        Long venueId,
        String venueName,
        LocalDate availableDate,
        LocalTime startTime,
        LocalTime endTime
) {
}