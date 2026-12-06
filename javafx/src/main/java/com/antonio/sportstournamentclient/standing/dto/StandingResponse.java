package com.antonio.sportstournamentclient.standing.dto;

/**
 * One line of the league table as returned by {@code GET /api/tournaments/{id}/standings}
 * (already sorted and ranked by the server).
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
