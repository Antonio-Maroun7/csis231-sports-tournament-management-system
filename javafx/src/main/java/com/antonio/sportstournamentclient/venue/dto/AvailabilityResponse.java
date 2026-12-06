package com.antonio.sportstournamentclient.venue.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * One availability window of a venue as returned by the API. The Register Venue form also uses it with
 * {@code id == null} for windows that are not saved yet.
 *
 * @param id            the window id ({@code null} while not saved)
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
