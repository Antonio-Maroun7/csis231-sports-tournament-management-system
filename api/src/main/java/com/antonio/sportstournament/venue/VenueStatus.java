package com.antonio.sportstournament.venue;

/**
 * Approval state of a {@link Venue}, stored in {@code venues.status}.
 * <pre>
 *   PENDING  --approve--> APPROVED --disable--> DISABLED --approve--> APPROVED
 *   PENDING  --reject---> REJECTED   (final)
 * </pre>
 * Only an APPROVED venue can host matches.
 */
public enum VenueStatus {
    /** Proposed by a team manager, waiting for an organizer's decision. */
    PENDING,
    /** Accepted: matches can be scheduled there. */
    APPROVED,
    /** Temporarily closed by an organizer; can be approved again. */
    DISABLED,
    /** Refused by an organizer; this is final. */
    REJECTED
}