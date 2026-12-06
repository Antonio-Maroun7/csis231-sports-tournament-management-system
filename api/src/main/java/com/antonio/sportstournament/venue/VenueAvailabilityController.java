package com.antonio.sportstournament.venue;

import com.antonio.sportstournament.security.CurrentUserService;
import com.antonio.sportstournament.venue.dto.AvailabilityRequest;
import com.antonio.sportstournament.venue.dto.AvailabilityResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoints for venue availability windows (base path {@code /api}). Every endpoint needs a valid JWT.
 * <pre>
 *   GET    /api/venues/{venueId}/availability   the windows of a venue (any logged-in user)
 *   POST   /api/venues/{venueId}/availability   add a window (venue team's manager or ADMIN), 201
 *   PUT    /api/availability/{id}               change a window (venue team's manager or ADMIN)
 *   DELETE /api/availability/{id}               remove a window (venue team's manager or ADMIN), 204
 * </pre>
 */
@RestController
@RequestMapping("/api")
public class VenueAvailabilityController {
    private final VenueAvailabilityService service;
    private final CurrentUserService currentUserService;

    public VenueAvailabilityController(VenueAvailabilityService service, CurrentUserService currentUserService) {
        this.service = service;
        this.currentUserService = currentUserService;
    }

    /**
     * {@code GET /api/venues/{venueId}/availability} - any logged-in user. Status 200; 404 unknown venue.
     *
     * @param venueId the venue id
     * @return the windows, by date then start time
     */
    @GetMapping("/venues/{venueId}/availability")
    public List<AvailabilityResponse> findByVenue(@PathVariable Long venueId) {
        return service.findByVenue(venueId);
    }

    /**
     * {@code POST /api/venues/{venueId}/availability} - the venue team's manager or an ADMIN.
     * Status 201; 400 invalid times or past date, 403 not the manager, 404 unknown venue,
     * 409 venue REJECTED/DISABLED or overlapping window.
     *
     * @param venueId        the venue id
     * @param request        the date and times
     * @param authentication the logged-in caller
     * @return the new window
     */
    @PostMapping("/venues/{venueId}/availability")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEAM_MANAGER', 'ADMIN')")
    public AvailabilityResponse create(@PathVariable Long venueId, @Valid @RequestBody AvailabilityRequest request,
                                       Authentication authentication) {
        return service.create(currentUserService.require(authentication), venueId, request);
    }

    /**
     * {@code PUT /api/availability/{id}} - the venue team's manager or an ADMIN. Same errors as create.
     *
     * @param id             the window id
     * @param request        the new date and times
     * @param authentication the logged-in caller
     * @return the updated window
     */
    @PutMapping("/availability/{id}")
    @PreAuthorize("hasAnyRole('TEAM_MANAGER', 'ADMIN')")
    public AvailabilityResponse update(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request,
                                       Authentication authentication) {
        return service.update(currentUserService.require(authentication), id, request);
    }

    /**
     * {@code DELETE /api/availability/{id}} - the venue team's manager or an ADMIN.
     * Status 204; 403 not the manager, 404 unknown window, 409 venue REJECTED/DISABLED.
     *
     * @param id             the window id
     * @param authentication the logged-in caller
     */
    @DeleteMapping("/availability/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('TEAM_MANAGER', 'ADMIN')")
    public void delete(@PathVariable Long id, Authentication authentication) {
        service.delete(currentUserService.require(authentication), id);
    }
}