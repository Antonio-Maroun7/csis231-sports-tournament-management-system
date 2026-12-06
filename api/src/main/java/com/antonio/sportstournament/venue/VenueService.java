package com.antonio.sportstournament.venue;

import com.antonio.sportstournament.exception.BadRequestException;
import com.antonio.sportstournament.exception.ConflictException;
import com.antonio.sportstournament.exception.ForbiddenException;
import com.antonio.sportstournament.exception.ResourceNotFoundException;
import com.antonio.sportstournament.team.Team;
import com.antonio.sportstournament.team.TeamService;
import com.antonio.sportstournament.user.User;
import com.antonio.sportstournament.venue.dto.VenueRequest;
import com.antonio.sportstournament.venue.dto.VenueResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for venues: registerVenue(), updateVenue(), deleteVenue(), approveVenue(),
 * rejectVenue(), disableVenue(), getVenues().
 * <ul>
 *   <li>Rule 1: a venue belongs to a team; only that team's manager (or an ADMIN) registers, edits or deletes it.</li>
 *   <li>Rule 2: a new venue is PENDING.</li>
 *   <li>Rule 3: a venue can be edited only while it is PENDING, and never moves to another team.</li>
 *   <li>Rule 4: status changes: approve PENDING or DISABLED, reject PENDING, disable APPROVED.
 *       Who may decide (ORGANIZER or ADMIN) is checked by {@code @PreAuthorize} on the controller.</li>
 *   <li>Rule 5: a venue already used by a match cannot be deleted (409 from the database);
 *       its availability windows are deleted with it (ON DELETE CASCADE).</li>
 * </ul>
 */
@Service
public class VenueService {
    private final VenueRepository repository;
    private final TeamService teamService;   // venue uses the team feature (one direction only)
    private final VenueMapper mapper;

    public VenueService(VenueRepository repository, TeamService teamService, VenueMapper mapper) {
        this.repository = repository;
        this.teamService = teamService;
        this.mapper = mapper;
    }

    /**
     * Lists venues, newest first, optionally only those with one status (e.g. the PENDING approval queue).
     *
     * @param status the status to keep, or null for all venues
     * @return the venues
     */
    @Transactional(readOnly = true)
    public List<VenueResponse> findAll(VenueStatus status) {
        List<Venue> venues = status == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findByStatusOrderByCreatedAtDesc(status);
        return venues.stream().map(mapper::toResponse).toList();
    }

    /**
     * Lists the venues of one team.
     *
     * @param teamId the team id
     * @return the team's venues, newest first
     * @throws ResourceNotFoundException if the team does not exist
     */
    @Transactional(readOnly = true)
    public List<VenueResponse> findByTeam(Long teamId) {
        teamService.findEntity(teamId);   // 404 if the team does not exist
        return repository.findByTeamIdOrderByCreatedAtDesc(teamId).stream().map(mapper::toResponse).toList();
    }

    /**
     * Returns one venue.
     *
     * @param id the venue id
     * @return the venue
     * @throws ResourceNotFoundException if it does not exist
     */
    @Transactional(readOnly = true)
    public VenueResponse findById(Long id) {
        return mapper.toResponse(findEntity(id));
    }

    /**
     * Rules 1-2: registers a new PENDING venue for a team managed by the caller.
     *
     * @param caller  the logged-in user (a TEAM_MANAGER or an ADMIN)
     * @param request the venue data
     * @return the new venue
     * @throws ResourceNotFoundException if the team does not exist
     * @throws ForbiddenException        if the caller does not manage the team
     */
    @Transactional
    public VenueResponse create(User caller, VenueRequest request) {
        Team team = teamService.findEntity(request.teamId());
        teamService.requireManagerOrAdmin(caller, team);
        return mapper.toResponse(repository.save(mapper.toEntity(request, team)));
    }

    /**
     * Rules 1 and 3: edits a PENDING venue.
     *
     * @param caller  the logged-in user (the team's manager or an ADMIN)
     * @param id      the venue id
     * @param request the new data; its teamId must be the venue's current team
     * @return the updated venue
     * @throws ResourceNotFoundException if the venue does not exist
     * @throws ForbiddenException        if the caller does not manage the venue's team
     * @throws BadRequestException       if the request tries to move the venue to another team
     * @throws ConflictException         if the venue is no longer PENDING
     */
    @Transactional
    public VenueResponse update(User caller, Long id, VenueRequest request) {
        Venue venue = findEntity(id);
        teamService.requireManagerOrAdmin(caller, venue.getTeam());
        if (!venue.getTeam().getId().equals(request.teamId())) {
            throw new BadRequestException("A venue cannot be moved to another team");
        }
        if (venue.getStatus() != VenueStatus.PENDING) {
            throw new ConflictException("Only a PENDING venue can be edited (this one is " + venue.getStatus() + ")");
        }
        mapper.updateEntity(venue, request);
        return mapper.toResponse(repository.save(venue));
    }

    /**
     * Rules 1 and 5: deletes a venue and its availability windows.
     *
     * @param caller the logged-in user (the team's manager or an ADMIN)
     * @param id     the venue id
     * @throws ResourceNotFoundException if the venue does not exist
     * @throws ForbiddenException        if the caller does not manage the venue's team
     * @throws org.springframework.dao.DataIntegrityViolationException if a match uses the venue (becomes 409)
     */
    @Transactional
    public void delete(User caller, Long id) {
        Venue venue = findEntity(id);
        teamService.requireManagerOrAdmin(caller, venue.getTeam());
        repository.delete(venue);
        repository.flush();   // run the DELETE now, so a match using the venue fails inside this method (409)
    }

    /**
     * Rule 4: approves a PENDING venue, or re-enables a DISABLED one.
     *
     * @param id the venue id
     * @return the venue, now APPROVED
     * @throws ResourceNotFoundException if the venue does not exist
     * @throws ConflictException         if the venue is APPROVED or REJECTED already
     */
    @Transactional
    public VenueResponse approve(Long id) {
        return changeStatus(id, VenueStatus.APPROVED, VenueStatus.PENDING, VenueStatus.DISABLED);
    }

    /**
     * Rule 4: rejects a PENDING venue. This is final.
     *
     * @param id the venue id
     * @return the venue, now REJECTED
     * @throws ResourceNotFoundException if the venue does not exist
     * @throws ConflictException         if the venue is not PENDING
     */
    @Transactional
    public VenueResponse reject(Long id) {
        return changeStatus(id, VenueStatus.REJECTED, VenueStatus.PENDING);
    }

    /**
     * Rule 4: disables an APPROVED venue; no new matches can be scheduled there.
     *
     * @param id the venue id
     * @return the venue, now DISABLED
     * @throws ResourceNotFoundException if the venue does not exist
     * @throws ConflictException         if the venue is not APPROVED
     */
    @Transactional
    public VenueResponse disable(Long id) {
        return changeStatus(id, VenueStatus.DISABLED, VenueStatus.APPROVED);
    }

    /**
     * Loads the venue entity (also used by the availability and match features).
     *
     * @param id the venue id
     * @return the Venue entity
     * @throws ResourceNotFoundException if it does not exist
     */
    public Venue findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found " + id));
    }

    /**
     * Helpers
     */
    // moves the venue to "target" only if its current status is one of "allowedFrom"
    private VenueResponse changeStatus(Long id, VenueStatus target, VenueStatus... allowedFrom) {
        Venue venue = findEntity(id);
        if (!List.of(allowedFrom).contains(venue.getStatus())) {
            throw new ConflictException("This venue is " + venue.getStatus() + " and cannot become " + target);
        }
        venue.setStatus(target);
        return mapper.toResponse(repository.save(venue));
    }
}