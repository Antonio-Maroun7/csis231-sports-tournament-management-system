package com.antonio.sportstournament.standing.dto;

/**
 * One line of the league table, as sent to clients (already sorted and ranked).
 *
 * @param rank     position in the table, from 1
 * @param teamId   the team's id
 * @param teamName the team's name
 * @param played   matches played (P)
 * @param won      wins (W)
 * @param drawn    draws (D)
 * @param lost     losses (L)
 * @param goalDiff goals scored minus goals conceded (GD)
 * @param points   3 per win, 1 per draw (Pts)
 */
public record StandingResponse(
        int rank,
        Long teamId,
        String teamName,
        int played,
        int won,
        int drawn,
        int lost,
        int goalDiff,
        int points
) {
}