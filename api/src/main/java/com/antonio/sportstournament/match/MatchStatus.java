package com.antonio.sportstournament.match;

/**
 * State of a {@link Match}, stored in {@code matches.status}.
 * <pre>
 *   SCHEDULED --enter result--> COMPLETED   (the result can still be corrected)
 *   SCHEDULED --cancel-------> CANCELLED    (frees the venue and the teams for that time)
 * </pre>
 */
public enum MatchStatus {
    /** Planned: has a venue and a time, no result yet. */
    SCHEDULED,
    /** Played: both scores are stored (the database requires them, ck_matches_completed_has_score). */
    COMPLETED,
    /** Called off: ignored by the double-booking checks. */
    CANCELLED
}