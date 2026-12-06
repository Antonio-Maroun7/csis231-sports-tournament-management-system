package com.antonio.sportstournament.match.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * JSON body of {@code POST /api/matches/{id}/result} (enter) and {@code PUT /api/matches/{id}/result}
 * (correct), e.g. {@code {"homeScore": 2, "awayScore": 1, "version": 0}}.
 *
 * @param homeScore goals of the home team, 0 to 99
 * @param awayScore goals of the away team, 0 to 99
 * @param version   the match version the client last read (optimistic locking: 409 if it changed meanwhile)
 */
public record MatchResultRequest(
        @NotNull @Min(0) @Max(99) Integer homeScore,
        @NotNull @Min(0) @Max(99) Integer awayScore,
        @NotNull Long version
) {
}