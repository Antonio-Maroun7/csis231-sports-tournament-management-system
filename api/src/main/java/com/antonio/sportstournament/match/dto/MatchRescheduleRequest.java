package com.antonio.sportstournament.match.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * JSON body of {@code PUT /api/matches/{id}} (reschedule): a new venue and time for a SCHEDULED match.
 * The teams and the tournament never change.
 *
 * @param venueId   an APPROVED venue
 * @param matchDate a date between the tournament's start and end dates
 * @param startTime inside one availability window of the venue
 * @param endTime   after startTime
 * @param version   the match version the client last read (optimistic locking: 409 if it changed meanwhile)
 */
public record MatchRescheduleRequest(
        @NotNull Long venueId,
        @NotNull LocalDate matchDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @NotNull Long version
) {
}