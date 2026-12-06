package com.antonio.sportstournamentclient.match.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Body of {@code POST /api/tournaments/{tournamentId}/matches}: schedules a new match.
 */
public record MatchRequest(
        Long homeTeamId,
        Long awayTeamId,
        Long venueId,
        LocalDate matchDate,
        LocalTime startTime,
        LocalTime endTime
) {
}
