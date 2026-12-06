package com.antonio.sportstournament.venue;

import com.antonio.sportstournament.team.Team;
import com.antonio.sportstournament.venue.dto.AvailabilityRequest;
import com.antonio.sportstournament.venue.dto.AvailabilityResponse;
import com.antonio.sportstournament.venue.dto.VenueRequest;
import com.antonio.sportstournament.venue.dto.VenueResponse;
import org.springframework.stereotype.Component;

/**
 * Converts between the venue entities ({@link Venue}, {@link VenueAvailability}) and their DTOs.
 * Controllers never see the entities.
 */
@Component
public class VenueMapper {

    /**
     * Builds a new venue for a team. The status always starts PENDING.
     *
     * @param request the validated request
     * @param team    the owning team
     * @return an unsaved Venue
     */
    public Venue toEntity(VenueRequest request, Team team) {
        Venue venue = new Venue();
        venue.setTeam(team);
        venue.setStatus(VenueStatus.PENDING);   // an organizer must approve it first
        updateEntity(venue, request);
        return venue;
    }

    /**
     * Copies the editable fields (name, location, capacity, surface) onto a venue. The team never changes.
     *
     * @param venue   the venue to change
     * @param request the validated request
     */
    public void updateEntity(Venue venue, VenueRequest request) {
        venue.setVenueName(request.venueName().trim());
        venue.setLocation(request.location().trim());
        venue.setCapacity(request.capacity());
        venue.setSurfaceType(request.surfaceType());
    }

    /**
     * Converts a venue to the JSON sent to clients, with its team and the team's manager.
     *
     * @param venue the entity (its team and the team's manager must be loadable)
     * @return the response DTO
     */
    public VenueResponse toResponse(Venue venue) {
        Team team = venue.getTeam();
        return new VenueResponse(
                venue.getId(),
                venue.getVenueName(),
                venue.getLocation(),
                venue.getCapacity(),
                venue.getSurfaceType(),
                team.getId(),
                team.getTeamName(),
                team.getManager().getId(),
                team.getManager().getName(),
                venue.getStatus(),
                venue.getCreatedAt()
        );
    }

    /**
     * Builds a new availability window for a venue.
     *
     * @param venue   the venue
     * @param request the validated request
     * @return an unsaved VenueAvailability
     */
    public VenueAvailability toEntity(Venue venue, AvailabilityRequest request) {
        VenueAvailability window = new VenueAvailability();
        window.setVenue(venue);
        updateEntity(window, request);
        return window;
    }

    /**
     * Copies the date and times onto a window. The venue never changes.
     *
     * @param window  the window to change
     * @param request the validated request
     */
    public void updateEntity(VenueAvailability window, AvailabilityRequest request) {
        window.setAvailableDate(request.availableDate());
        window.setStartTime(request.startTime());
        window.setEndTime(request.endTime());
    }

    /**
     * Converts a window to the JSON sent to clients.
     *
     * @param window the entity (its venue must be loadable)
     * @return the response DTO
     */
    public AvailabilityResponse toResponse(VenueAvailability window) {
        return new AvailabilityResponse(
                window.getId(),
                window.getVenue().getId(),
                window.getVenue().getVenueName(),
                window.getAvailableDate(),
                window.getStartTime(),
                window.getEndTime()
        );
    }
}