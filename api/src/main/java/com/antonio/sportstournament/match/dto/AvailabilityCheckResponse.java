package com.antonio.sportstournament.match.dto;

/**
 * Answer of {@code GET /api/matches/check}: can a match be played at this venue at this time?
 *
 * @param available          true if the venue is approved, open and free at that time
 * @param message            why not (or a confirmation), ready to show to the user
 * @param conflictingMatchId the match already booked there at that time, or null
 */
public record AvailabilityCheckResponse(boolean available, String message, Long conflictingMatchId) {
}