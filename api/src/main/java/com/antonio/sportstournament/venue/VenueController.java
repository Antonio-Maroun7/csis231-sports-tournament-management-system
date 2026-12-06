package com.antonio.sportstournament.venue;

import com.antonio.sportstournament.security.CurrentUserService;
import com.antonio.sportstournament.venue.dto.VenueRequest;
import com.antonio.sportstournament.venue.dto.VenueResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoints for venues (base path {@code /api}). Every endpoint needs a valid JWT (401 otherwise);
 * role rules are declared with {@code @PreAuthorize} (403 otherwise).
 * <pre>
 *   GET    /api/venues?status=PENDING    all venues, or only one status (any logged-in user)
 *   GET    /api/venues/{id}              one venue (any logged-in user)
 *   GET    /api/teams/{teamId}/venues    the venues of a team (any logged-in user)
 *   POST   /api/venues                   register a venue (TEAM_MANAGER of the team, or ADMIN), 201
 *   PUT    /api/venues/{id}              edit a PENDING venue (its team's manager, or ADMIN)
 *   DELETE /api/venues/{id}              delete a venue (its team's manager, or ADMIN), 204
 *   PUT    /api/venues/{id}/approve      approve (ORGANIZER or ADMIN)
 *   PUT    /api/venues/{id}/reject       reject (ORGANIZER or ADMIN)
 *   PUT    /api/venues/{id}/disable      disable (ORGANIZER or ADMIN)
 * </pre>
 */
@RestController
@RequestMapping("/api")
public class VenueController {
    private final VenueService service;
    private final CurrentUserService currentUserService;

    public VenueController(VenueService service, CurrentUserService currentUserService) {
        this.service = service;
        this.currentUserService = currentUserService;
    }

    /**
     * {@code GET /api/venues} - any logged-in user. Status 200; 400 for an unknown status.
     *
     * @param status optional filter: PENDING, APPROVED, DISABLED or REJECTED
     * @return the venues, newest first
     */
    @GetMapping("/venues")
    public List<VenueResponse> findAll(@RequestParam(required = false) VenueStatus status) {
        return service.findAll(status);
    }

    /**
     * {@code GET /api/venues/{id}} - any logged-in user. Status 200; 404 if the venue does not exist.
     *
     * @param id the venue id
     * @return the venue
     */
    @GetMapping("/venues/{id}")
    public VenueResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    /**
     * {@code GET /api/teams/{teamId}/venues} - any logged-in user. Status 200; 404 if the team does not exist.
     *
     * @param teamId the team id
     * @return the team's venues, newest first
     */
    @GetMapping("/teams/{teamId}/venues")
    public List<VenueResponse> findByTeam(@PathVariable Long teamId) {
        return service.findByTeam(teamId);
    }

    /**
     * {@code POST /api/venues} - TEAM_MANAGER or ADMIN; a TEAM_MANAGER only for his own team.
     * The venue starts PENDING. Status 201; 400 invalid body, 403 not the team's manager, 404 unknown team.
     *
     * @param request        the venue data
     * @param authentication the logged-in caller
     * @return the new venue
     */
    @PostMapping("/venues")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEAM_MANAGER', 'ADMIN')")
    public VenueResponse create(@Valid @RequestBody VenueRequest request, Authentication authentication) {
        return service.create(currentUserService.require(authentication), request);
    }

    /**
     * {@code PUT /api/venues/{id}} - the team's manager or an ADMIN, only while the venue is PENDING.
     * Status 200; 400 invalid body or another team, 403 not the manager, 404 unknown venue, 409 not PENDING.
     *
     * @param id             the venue id
     * @param request        the new data
     * @param authentication the logged-in caller
     * @return the updated venue
     */
    @PutMapping("/venues/{id}")
    @PreAuthorize("hasAnyRole('TEAM_MANAGER', 'ADMIN')")
    public VenueResponse update(@PathVariable Long id, @Valid @RequestBody VenueRequest request,
                                Authentication authentication) {
        return service.update(currentUserService.require(authentication), id, request);
    }

    /**
     * {@code DELETE /api/venues/{id}} - the team's manager or an ADMIN; its windows are deleted too.
     * Status 204; 403 not the manager, 404 unknown venue, 409 a match uses the venue.
     *
     * @param id             the venue id
     * @param authentication the logged-in caller
     */
    @DeleteMapping("/venues/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('TEAM_MANAGER', 'ADMIN')")
    public void delete(@PathVariable Long id, Authentication authentication) {
        service.delete(currentUserService.require(authentication), id);
    }

    /**
     * {@code PUT /api/venues/{id}/approve} - ORGANIZER or ADMIN. PENDING or DISABLED becomes APPROVED.
     * Status 200; 403 wrong role, 404 unknown venue, 409 wrong current status.
     *
     * @param id the venue id
     * @return the APPROVED venue
     */
    @PutMapping("/venues/{id}/approve")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public VenueResponse approve(@PathVariable Long id) {
        return service.approve(id);
    }

    /**
     * {@code PUT /api/venues/{id}/reject} - ORGANIZER or ADMIN. PENDING becomes REJECTED.
     * Status 200; 403 wrong role, 404 unknown venue, 409 not PENDING.
     *
     * @param id the venue id
     * @return the REJECTED venue
     */
    @PutMapping("/venues/{id}/reject")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public VenueResponse reject(@PathVariable Long id) {
        return service.reject(id);
    }

    /**
     * {@code PUT /api/venues/{id}/disable} - ORGANIZER or ADMIN. APPROVED becomes DISABLED.
     * Status 200; 403 wrong role, 404 unknown venue, 409 not APPROVED.
     *
     * @param id the venue id
     * @return the DISABLED venue
     */
    @PutMapping("/venues/{id}/disable")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public VenueResponse disable(@PathVariable Long id) {
        return service.disable(id);
    }
}