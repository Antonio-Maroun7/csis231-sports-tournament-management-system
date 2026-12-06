package com.antonio.sportstournamentclient.venue.dto;

/**
 * JSON body of {@code POST /api/venues} and {@code PUT /api/venues/{id}}.
 *
 * @param teamId      the owning team (it cannot change when editing)
 * @param venueName   the venue's name (required, at most 100 characters)
 * @param location    where it is (required, at most 150 characters)
 * @param capacity    number of spectators (1 to 100000)
 * @param surfaceType INDOOR or OUTDOOR
 */
public record VenueRequest(Long teamId, String venueName, String location, Integer capacity, String surfaceType) {
}
