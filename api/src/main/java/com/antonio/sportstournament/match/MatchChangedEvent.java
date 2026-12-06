package com.antonio.sportstournament.match;

import com.antonio.sportstournament.match.dto.MatchResponse;

/**
 * Carries a match snapshot for delivery after its transaction commits.
 *
 * @param tournamentId the tournament whose subscribers should receive the update
 * @param changeType the committed change
 * @param match the match snapshot after the change
 */
public record MatchChangedEvent(Long tournamentId, MatchChangeType changeType, MatchResponse match) {
}
