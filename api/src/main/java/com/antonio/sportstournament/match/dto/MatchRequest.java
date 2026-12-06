package com.antonio.sportstournament.match.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * JSON body of {@code POST /api/tournaments/{tournamentId}/matches}, e.g.
 * {@code {"homeTeamId": 1, "awayTeamId": 2, "venueId": 1, "matchDate": "2026-12-20",
 * "startTime": "18:00", "endTime": "19:30"}}.
 *
 * @param homeTeamId the home team (APPROVED in the tournament)
 * @param awayTeamId the away team (APPROVED in the tournament, not the home team)
 * @param venueId    an APPROVED venue
 * @param matchDate  a date between the tournament's start and end dates
 * @param startTime  inside one availability window of the venue
 * @param endTime    after startTime, inside the same window
 */
public record MatchRequest(
        @NotNull Long homeTeamId,
        @NotNull Long awayTeamId,
        @NotNull Long venueId,
        @NotNull LocalDate matchDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime
) {
}