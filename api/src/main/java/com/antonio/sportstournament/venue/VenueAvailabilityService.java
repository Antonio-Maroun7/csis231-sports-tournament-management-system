package com.antonio.sportstournament.venue;

import com.antonio.sportstournament.exception.BadRequestException;
import com.antonio.sportstournament.exception.ConflictException;
import com.antonio.sportstournament.exception.ForbiddenException;
import com.antonio.sportstournament.exception.ResourceNotFoundException;
import com.antonio.sportstournament.team.TeamService;
import com.antonio.sportstournament.user.User;
import com.antonio.sportstournament.venue.dto.AvailabilityRequest;
import com.antonio.sportstournament.venue.dto.AvailabilityResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Business logic for venue availability windows: addVenueAvailability(), updateVenueAvailability(),
 * removeVenueAvailability(), getVenueAvailability(), plus the check used when a match is scheduled.
 * <ul>
 *   <li>Rule 1: only the manager of the venue's team (or an ADMIN) adds, edits or removes windows.</li>
 *   <li>Rule 2: windows can change only while the venue is PENDING or APPROVED.</li>
 *   <li>Rule 3: the end time is after the start time, and the date is not in the past.</li>
 *   <li>Rule 4: two windows of the same venue on the same date may not overlap. The database enforces
 *       it too (exclusion constraint {@code ex_va_no_overlap}), so two simultaneous requests cannot both win.</li>
 * </ul>
 */
@Service
public class VenueAvailabilityService {
    private final VenueAvailabilityRepository repository;
    private final VenueService venueService;
    private final TeamService teamService;
    private final VenueMapper mapper;

    public VenueAvailabilityService(VenueAvailabilityRepository repository, VenueService venueService,
                                    TeamService teamService, VenueMapper mapper) {
        this.repository = repository;
        this.venueService = venueService;
        this.teamService = teamService;
        this.mapper = mapper;
    }

    /**
     * Lists the availability windows of a venue.
     *
     * @param venueId the venue id
     * @return its windows, by date then start time
     * @throws ResourceNotFoundException if the venue does not exist
     */
    @Transactional(readOnly = true)
    public List<AvailabilityResponse> findByVenue(Long venueId) {
        venueService.findEntity(venueId);   // 404 if the venue does not exist
        return repository.findByVenueIdOrderByAvailableDateAscStartTimeAsc(venueId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Rules 1-4: adds a window to a venue.
     *
     * @param caller  the logged-in user (the venue team's manager or an ADMIN)
     * @param venueId the venue id
     * @param request the date and times
     * @return the new window
     * @throws ResourceNotFoundException if the venue does not exist
     * @throws ForbiddenException        if the caller does not manage the venue's team
     * @throws BadRequestException       if the end is not after the start, or the date is in the past
     * @throws ConflictException         if the venue is REJECTED/DISABLED or the window overlaps another one
     */
    @Transactional
    public AvailabilityResponse create(User caller, Long venueId, AvailabilityRequest request) {
        Venue venue = venueService.findEntity(venueId);
        checkCanChange(caller, venue);
        checkWindow(venueId, request, 0L);   // 0 = no window to ignore (ids start at 1)
        return mapper.toResponse(repository.save(mapper.toEntity(venue, request)));
    }

    /**
     * Rules 1-4: changes the date or times of a window.
     *
     * @param caller  the logged-in user (the venue team's manager or an ADMIN)
     * @param id      the window id
     * @param request the new date and times
     * @return the updated window
     * @throws ResourceNotFoundException if the window does not exist
     * @throws ForbiddenException        if the caller does not manage the venue's team
     * @throws BadRequestException       if the end is not after the start, or the date is in the past
     * @throws ConflictException         if the venue is REJECTED/DISABLED or the window overlaps another one
     */
    @Transactional
    public AvailabilityResponse update(User caller, Long id, AvailabilityRequest request) {
        VenueAvailability window = findEntity(id);
        checkCanChange(caller, window.getVenue());
        checkWindow(window.getVenue().getId(), request, id);   // ignore the window itself
        mapper.updateEntity(window, request);
        return mapper.toResponse(repository.save(window));
    }

    /**
     * Rules 1-2: removes a window.
     *
     * @param caller the logged-in user (the venue team's manager or an ADMIN)
     * @param id     the window id
     * @throws ResourceNotFoundException if the window does not exist
     * @throws ForbiddenException        if the caller does not manage the venue's team
     * @throws ConflictException         if the venue is REJECTED or DISABLED
     */
    @Transactional
    public void delete(User caller, Long id) {
        VenueAvailability window = findEntity(id);
        checkCanChange(caller, window.getVenue());
        repository.delete(window);
    }

    /**
     * Used by the match feature: is the venue open for the whole time {@code [start, end)} on that date?
     *
     * @param venueId the venue id
     * @param date    the match date
     * @param start   the match start time
     * @param end     the match end time
     * @return true if one window of that date contains the whole slot
     */
    @Transactional(readOnly = true)
    public boolean isWithinAvailability(Long venueId, LocalDate date, LocalTime start, LocalTime end) {
        return repository.countContaining(venueId, date, start, end) > 0;
    }

    /**
     * Loads one window.
     *
     * @param id the window id
     * @return the VenueAvailability entity
     * @throws ResourceNotFoundException if it does not exist
     */
    public VenueAvailability findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Availability window not found " + id));
    }

    /**
     * Helpers
     */
    // Rules 1-2
    private void checkCanChange(User caller, Venue venue) {
        teamService.requireManagerOrAdmin(caller, venue.getTeam());
        if (venue.getStatus() == VenueStatus.REJECTED || venue.getStatus() == VenueStatus.DISABLED) {
            throw new ConflictException("The availability of a " + venue.getStatus() + " venue cannot be changed");
        }
    }

    // Rules 3-4
    private void checkWindow(Long venueId, AvailabilityRequest request, Long excludeId) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("The end time must be after the start time");
        }
        if (request.availableDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("The date cannot be in the past");
        }
        long overlapping = repository.countOverlapping(venueId, request.availableDate(),
                request.startTime(), request.endTime(), excludeId);
        if (overlapping > 0) {
            throw new ConflictException("This time overlaps another availability window of the venue on "
                    + request.availableDate());
        }
    }
}