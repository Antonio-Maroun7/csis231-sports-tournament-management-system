package com.antonio.sportstournament.venue;

/**
 * Kind of playing surface of a {@link Venue}, stored in {@code venues.surface_type}
 * (the database CHECK constraint {@code ck_venues_surface} allows only these values).
 */
public enum SurfaceType {
    /** A covered hall or gym. */
    INDOOR,
    /** An open-air pitch or court. */
    OUTDOOR
}