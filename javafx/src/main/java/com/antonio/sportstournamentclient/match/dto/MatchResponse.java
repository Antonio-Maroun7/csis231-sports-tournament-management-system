package com.antonio.sportstournamentclient.match.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * One match as returned by /api/matches and /api/tournaments/{id}/matches.
 * status = SCHEDULED | COMPLETED | CANCELLED; the scores are null until the result is entered.
 * {@code version} must be sent back when the match is changed (the server answers 409 if it is outdated).
 */
public record MatchResponse(
        Long id,
        Long tournamentId,
        String tournamentName,
        Long organizerId,
        Long homeTeamId,
        String homeTeamName,
        Long awayTeamId,
        String awayTeamName,
        Long venueId,
        String venueName,
        String venueLocation,
        LocalDate matchDate,
        LocalTime startTime,
        LocalTime endTime,
        Integer homeScore,
        Integer awayScore,
        String status,
        Long version
) {
}
