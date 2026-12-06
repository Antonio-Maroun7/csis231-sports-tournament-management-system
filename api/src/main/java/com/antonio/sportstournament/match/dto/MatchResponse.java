package com.antonio.sportstournament.match.dto;

import com.antonio.sportstournament.match.MatchStatus;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * JSON returned for a match.
 *
 * @param id             the match id
 * @param tournamentId   the tournament's id
 * @param tournamentName the tournament's name
 * @param organizerId    the tournament organizer's id (the client uses it to show the organizer's buttons)
 * @param homeTeamId     the home team's id
 * @param homeTeamName   the home team's name
 * @param awayTeamId     the away team's id
 * @param awayTeamName   the away team's name
 * @param venueId        the venue's id
 * @param venueName      the venue's name
 * @param venueLocation  where the venue is
 * @param matchDate      the date
 * @param startTime      when it starts
 * @param endTime        when it ends
 * @param homeScore      the home team's goals (null until played)
 * @param awayScore      the away team's goals (null until played)
 * @param status         SCHEDULED, COMPLETED or CANCELLED
 * @param version        the optimistic-locking version; send it back when changing the match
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
        MatchStatus status,
        Long version
) {
}