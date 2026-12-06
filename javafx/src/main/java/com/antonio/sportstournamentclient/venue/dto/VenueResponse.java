package com.antonio.sportstournamentclient.venue.dto;

import java.time.LocalDateTime;

/**
 * A venue as returned by the API.
 *
 * @param id          the venue id
 * @param venueName   the venue's name
 * @param location    where it is
 * @param capacity    number of spectators
 * @param surfaceType INDOOR or OUTDOOR
 * @param teamId      the owning team's id
 * @param teamName    the owning team's name
 * @param managerId   the id of the team's manager (decides who sees Edit/Delete)
 * @param managerName the team manager's name
 * @param status      PENDING, APPROVED, DISABLED or REJECTED
 * @param createdAt   when the venue was proposed
 */
public record VenueResponse(
        Long id,
        String venueName,
        String location,
        Integer capacity,
        String surfaceType,
        Long teamId,
        String teamName,
        Long managerId,
        String managerName,
        String status,
        LocalDateTime createdAt
) {
}
