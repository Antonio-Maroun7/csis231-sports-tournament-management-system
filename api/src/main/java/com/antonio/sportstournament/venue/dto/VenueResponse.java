package com.antonio.sportstournament.venue.dto;

import com.antonio.sportstournament.venue.SurfaceType;
import com.antonio.sportstournament.venue.VenueStatus;

import java.time.LocalDateTime;

/**
 * JSON returned for a venue.
 *
 * @param id          the venue id
 * @param venueName   the venue's name
 * @param location    where it is
 * @param capacity    number of spectators
 * @param surfaceType INDOOR or OUTDOOR
 * @param teamId      the owning team's id
 * @param teamName    the owning team's name
 * @param managerId   the id of the team's manager (the client uses it to show the Edit/Delete buttons)
 * @param managerName the team manager's name
 * @param status      PENDING, APPROVED, DISABLED or REJECTED
 * @param createdAt   when the venue was proposed
 */
public record VenueResponse(
        Long id,
        String venueName,
        String location,
        Integer capacity,
        SurfaceType surfaceType,
        Long teamId,
        String teamName,
        Long managerId,
        String managerName,
        VenueStatus status,
        LocalDateTime createdAt
) {
}