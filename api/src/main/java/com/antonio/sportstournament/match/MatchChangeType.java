package com.antonio.sportstournament.match;

/**
 * Describes a committed match change published to live-match subscribers.
 */
public enum MatchChangeType {
    /** A match was scheduled. */
    SCHEDULED,
    /** A scheduled match was moved to a different time or venue. */
    RESCHEDULED,
    /** A scheduled match was cancelled. */
    CANCELLED,
    /** A match received or had its result corrected. */
    RESULT_RECORDED
}
