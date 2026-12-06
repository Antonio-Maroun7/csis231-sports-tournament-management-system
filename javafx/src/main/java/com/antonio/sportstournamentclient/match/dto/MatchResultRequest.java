package com.antonio.sportstournamentclient.match.dto;

/**
 * Body of {@code POST/PUT /api/matches/{id}/result}: the scores (0-99) and the version the client read.
 */
public record MatchResultRequest(Integer homeScore, Integer awayScore, Long version) {
}
