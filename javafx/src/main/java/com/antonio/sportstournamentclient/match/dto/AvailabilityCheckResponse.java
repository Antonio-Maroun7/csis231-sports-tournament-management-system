package com.antonio.sportstournamentclient.match.dto;

/**
 * Answer of {@code GET /api/matches/check}: is the venue approved, open and free at that time?
 * {@code message} is ready to show; {@code conflictingMatchId} is the match already booked there, or null.
 */
public record AvailabilityCheckResponse(boolean available, String message, Long conflictingMatchId) {
}
