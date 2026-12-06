package com.antonio.sportstournamentclient.match.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Body of {@code PUT /api/matches/{id}}: a new venue and time for a SCHEDULED match,
 * with the version the client read (optimistic locking).
 */
public record MatchRescheduleRequest(
        Long venueId,
        LocalDate matchDate,
        LocalTime startTime,
        LocalTime endTime,
        Long version
) {
}
