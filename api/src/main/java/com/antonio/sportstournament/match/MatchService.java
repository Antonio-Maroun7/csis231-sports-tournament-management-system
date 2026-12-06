package com.antonio.sportstournament.match;

import com.antonio.sportstournament.exception.BadRequestException;
import com.antonio.sportstournament.exception.ConflictException;
import com.antonio.sportstournament.exception.ForbiddenException;
import com.antonio.sportstournament.exception.ResourceNotFoundException;
import com.antonio.sportstournament.match.dto.AvailabilityCheckResponse;
import com.antonio.sportstournament.match.dto.MatchRequest;
import com.antonio.sportstournament.match.dto.MatchRescheduleRequest;
import com.antonio.sportstournament.match.dto.MatchResponse;
import com.antonio.sportstournament.match.dto.MatchResultRequest;
import com.antonio.sportstournament.registration.RegistrationService;
import com.antonio.sportstournament.team.Team;
import com.antonio.sportstournament.team.TeamService;
import com.antonio.sportstournament.tournament.Tournament;
import com.antonio.sportstournament.tournament.TournamentService;
import com.antonio.sportstournament.tournament.TournamentStatus;
import com.antonio.sportstournament.user.User;
import com.antonio.sportstournament.venue.Venue;
import com.antonio.sportstournament.venue.VenueAvailabilityService;
import com.antonio.sportstournament.venue.VenueService;
import com.antonio.sportstournament.venue.VenueStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.antonio.sportstournament.standing.StandingService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Business logic for matches: scheduleMatch(), updateMatch(), cancelMatch(), enterMatchResult(),
 * updateMatchResult(), checkVenueAvailability(), getMatchesByTournament(), getMatchesByTeam().
 * Only the tournament's organizer (or an ADMIN) changes its matches.
 * <p>Scheduling rules (create and reschedule), checked in this order:</p>
 * <ol>
 *   <li>The home and away teams are different (400).</li>
 *   <li>The end time is after the start time (400).</li>
 *   <li>The tournament is OPEN or IN_PROGRESS (409).</li>
 *   <li>The date is between the tournament's start and end dates (400).</li>
 *   <li>Both teams are APPROVED in the tournament (409).</li>
 *   <li>The venue is APPROVED (409).</li>
 *   <li>The time is inside one availability window of the venue on that date (409).</li>
 *   <li>No double booking of the venue: no other non-cancelled match there at an overlapping time (409).
 *       PostgreSQL enforces it too ({@code ex_matches_venue_no_overlap}), so two simultaneous requests
 *       cannot both succeed.</li>
 *   <li>No double booking of a team: neither team plays another match at an overlapping time (409).</li>
 * </ol>
 * <p>Result rules: a result is entered only for a SCHEDULED match and corrected only for a COMPLETED one,
 * while the tournament is IN_PROGRESS. Changes carry the version the client read (optimistic locking):
 * if someone else changed the match meanwhile, the request gets 409 instead of overwriting their change.</p>
 */
@Service
public class MatchService {
    private final MatchRepository repository;
    private final TournamentService tournamentService;
    private final TeamService teamService;
    private final VenueService venueService;
    private final VenueAvailabilityService availabilityService;
    private final RegistrationService registrationService;
    private final StandingService standingService;
    private final MatchMapper mapper;;
    private final ApplicationEventPublisher eventPublisher;

    public MatchService(MatchRepository repository, TournamentService tournamentService, TeamService teamService,
                        VenueService venueService, VenueAvailabilityService availabilityService,
                        RegistrationService registrationService, StandingService standingService,
                        MatchMapper mapper, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.tournamentService = tournamentService;
        this.teamService = teamService;
        this.venueService = venueService;
        this.availabilityService = availabilityService;
        this.registrationService = registrationService;
        this.standingService = standingService;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Lists the matches of a tournament.
     *
     * @param tournamentId the tournament id
     * @return its matches, by date then start time
     * @throws ResourceNotFoundException if the tournament does not exist
     */
    @Transactional(readOnly = true)
    public List<MatchResponse> findByTournament(Long tournamentId) {
        tournamentService.findEntity(tournamentId);
        return repository.findByTournamentIdOrderByMatchDateAscStartTimeAsc(tournamentId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Lists the matches a team plays (home or away).
     *
     * @param teamId the team id
     * @return its matches, by date then start time
     * @throws ResourceNotFoundException if the team does not exist
     */
    @Transactional(readOnly = true)
    public List<MatchResponse> findByTeam(Long teamId) {
        teamService.findEntity(teamId);
        return repository.findByTeam(teamId).stream().map(mapper::toResponse).toList();
    }

    /**
     * Returns one match.
     *
     * @param id the match id
     * @return the match
     * @throws ResourceNotFoundException if it does not exist
     */
    @Transactional(readOnly = true)
    public MatchResponse findById(Long id) {
        return mapper.toResponse(findEntity(id));
    }

    /**
     * checkVenueAvailability(): runs rules 2, 6, 7 and 8 without throwing, so the client can show
     * "free" or the reason before scheduling.
     *
     * @param venueId        the venue id
     * @param date           the date
     * @param start          the start time
     * @param end            the end time
     * @param excludeMatchId a match to ignore (the one being rescheduled), or 0
     * @return available or not, with the reason and the conflicting match if any
     * @throws ResourceNotFoundException if the venue does not exist
     */
    @Transactional(readOnly = true)
    public AvailabilityCheckResponse checkAvailability(Long venueId, LocalDate date, LocalTime start, LocalTime end,
                                                       Long excludeMatchId) {
        if (!end.isAfter(start)) {
            return new AvailabilityCheckResponse(false, "The end time must be after the start time", null);
        }
        Venue venue = venueService.findEntity(venueId);
        if (venue.getStatus() != VenueStatus.APPROVED) {
            return new AvailabilityCheckResponse(false, "The venue is not approved (status: " + venue.getStatus() + ")", null);
        }
        if (!availabilityService.isWithinAvailability(venueId, date, start, end)) {
            return new AvailabilityCheckResponse(false, "The venue is not available at that time", null);
        }
        List<Match> conflicts = repository.findVenueConflicts(venueId, date, start, end, excludeMatchId,
                MatchStatus.CANCELLED);
        if (!conflicts.isEmpty()) {
            return new AvailabilityCheckResponse(false, "Venue is already reserved during this time.",
                    conflicts.get(0).getId());
        }
        return new AvailabilityCheckResponse(true, "The venue is free at that time", null);
    }

    /**
     * scheduleMatch(): rules 1-9, then saves a SCHEDULED match.
     *
     * @param caller       the logged-in user (the tournament's organizer or an ADMIN)
     * @param tournamentId the tournament id
     * @param request      teams, venue, date and times
     * @return the new match
     * @throws ResourceNotFoundException if the tournament, a team or the venue does not exist
     * @throws ForbiddenException        if the caller does not organize the tournament
     * @throws BadRequestException       for rules 1, 2 and 4
     * @throws ConflictException         for rules 3 and 5 to 9
     */
    @Transactional
    public MatchResponse schedule(User caller, Long tournamentId, MatchRequest request) {
        Tournament tournament = tournamentService.findEntity(tournamentId);
        tournamentService.requireOrganizerOrAdmin(caller, tournament);
        if (request.homeTeamId().equals(request.awayTeamId())) {
            throw new BadRequestException("A team cannot play against itself");
        }
        checkTimes(request.startTime(), request.endTime());
        checkTournamentAcceptsMatches(tournament, request.matchDate());
        Team home = teamService.findEntity(request.homeTeamId());
        Team away = teamService.findEntity(request.awayTeamId());
        requireApproved(tournament, home);
        requireApproved(tournament, away);
        Venue venue = venueService.findEntity(request.venueId());
        checkSlot(venue, request.matchDate(), request.startTime(), request.endTime(), 0L, home, away);

        Match match = mapper.toEntity(tournament, home, away, venue, request);
        // flush now: if a parallel request booked the venue a moment ago, the exclusion constraint fails here (409)
        Match saved = repository.saveAndFlush(match);
        publishChange(saved, MatchChangeType.SCHEDULED);
        return mapper.toResponse(saved);
    }

    /**
     * updateMatch(): moves a SCHEDULED match to another venue or time (rules 2-4 and 6-9 again,
     * ignoring the match itself).
     *
     * @param caller  the logged-in user (the tournament's organizer or an ADMIN)
     * @param id      the match id
     * @param request the new venue, date and times, and the version the client read
     * @return the rescheduled match
     * @throws ResourceNotFoundException if the match or the venue does not exist
     * @throws ForbiddenException        if the caller does not organize the tournament
     * @throws BadRequestException       for rules 2 and 4
     * @throws ConflictException         if the match is not SCHEDULED, is outdated, or breaks rules 3 and 6 to 9
     */
    @Transactional
    public MatchResponse reschedule(User caller, Long id, MatchRescheduleRequest request) {
        Match match = findEntity(id);
        tournamentService.requireOrganizerOrAdmin(caller, match.getTournament());
        checkVersion(match, request.version());
        requireStatus(match, MatchStatus.SCHEDULED, "Only a SCHEDULED match can be rescheduled");
        checkTimes(request.startTime(), request.endTime());
        checkTournamentAcceptsMatches(match.getTournament(), request.matchDate());
        Venue venue = venueService.findEntity(request.venueId());
        checkSlot(venue, request.matchDate(), request.startTime(), request.endTime(), match.getId(),
                match.getHomeTeam(), match.getAwayTeam());

        match.setVenue(venue);
        match.setMatchDate(request.matchDate());
        match.setStartTime(request.startTime());
        match.setEndTime(request.endTime());
        Match saved = repository.saveAndFlush(match);
        publishChange(saved, MatchChangeType.RESCHEDULED);
        return mapper.toResponse(saved);
    }

    /**
     * cancelMatch(): a SCHEDULED match becomes CANCELLED; its venue and teams are free again at that time.
     *
     * @param caller the logged-in user (the tournament's organizer or an ADMIN)
     * @param id     the match id
     * @return the cancelled match
     * @throws ResourceNotFoundException if the match does not exist
     * @throws ForbiddenException        if the caller does not organize the tournament
     * @throws ConflictException         if the match is not SCHEDULED
     */
    @Transactional
    public MatchResponse cancel(User caller, Long id) {
        Match match = findEntity(id);
        tournamentService.requireOrganizerOrAdmin(caller, match.getTournament());
        requireStatus(match, MatchStatus.SCHEDULED, "Only a SCHEDULED match can be cancelled");
        match.setStatus(MatchStatus.CANCELLED);
        Match saved = repository.saveAndFlush(match);
        publishChange(saved, MatchChangeType.CANCELLED);
        return mapper.toResponse(saved);
    }

    /**
     * enterMatchResult(): stores the scores of a SCHEDULED match, which becomes COMPLETED.
     *
     * @param caller  the logged-in user (the tournament's organizer or an ADMIN)
     * @param id      the match id
     * @param request the scores and the version the client read
     * @return the completed match
     * @throws ResourceNotFoundException if the match does not exist
     * @throws ForbiddenException        if the caller does not organize the tournament
     * @throws ConflictException         if the match is not SCHEDULED, is outdated, or the tournament is not IN_PROGRESS
     */
    @Transactional
    public MatchResponse enterResult(User caller, Long id, MatchResultRequest request) {
        Match match = findEntity(id);
        tournamentService.requireOrganizerOrAdmin(caller, match.getTournament());
        checkVersion(match, request.version());
        requireStatus(match, MatchStatus.SCHEDULED,
                "A result can only be entered for a SCHEDULED match. Use the correction instead.");
        requireInProgress(match.getTournament());
        match.setHomeScore(request.homeScore());
        match.setAwayScore(request.awayScore());
        match.setStatus(MatchStatus.COMPLETED);
        Match saved = repository.saveAndFlush(match);
        standingService.recalculate(match.getTournament());   // same transaction: both are saved, or neither
        publishChange(saved, MatchChangeType.RESULT_RECORDED);
        return mapper.toResponse(saved);
    }

    /**
     * updateMatchResult(): corrects the scores of a COMPLETED match.
     *
     * @param caller  the logged-in user (the tournament's organizer or an ADMIN)
     * @param id      the match id
     * @param request the corrected scores and the version the client read
     * @return the corrected match
     * @throws ResourceNotFoundException if the match does not exist
     * @throws ForbiddenException        if the caller does not organize the tournament
     * @throws ConflictException         if the match is not COMPLETED, is outdated, or the tournament is not IN_PROGRESS
     */
    @Transactional
    public MatchResponse correctResult(User caller, Long id, MatchResultRequest request) {
        Match match = findEntity(id);
        tournamentService.requireOrganizerOrAdmin(caller, match.getTournament());
        checkVersion(match, request.version());
        requireStatus(match, MatchStatus.COMPLETED, "Only the result of a COMPLETED match can be corrected");
        requireInProgress(match.getTournament());
        match.setHomeScore(request.homeScore());
        match.setAwayScore(request.awayScore());
        Match saved = repository.saveAndFlush(match);
        standingService.recalculate(match.getTournament());   // the corrected score changes the table too
        publishChange(saved, MatchChangeType.RESULT_RECORDED);
        return mapper.toResponse(saved);
    }

    private void publishChange(Match match, MatchChangeType changeType) {
        eventPublisher.publishEvent(new MatchChangedEvent(match.getTournament().getId(), changeType,
                mapper.toResponse(match)));
    }

    /**
     * Loads the match entity.
     *
     * @param id the match id
     * @return the Match entity
     * @throws ResourceNotFoundException if it does not exist
     */
    public Match findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found " + id));
    }

    /**
     * Helpers
     */
    // Rule 2
    private void checkTimes(LocalTime start, LocalTime end) {
        if (!end.isAfter(start)) {
            throw new BadRequestException("The end time must be after the start time");
        }
    }

    // Rules 3-4
    private void checkTournamentAcceptsMatches(Tournament tournament, LocalDate date) {
        TournamentStatus status = tournament.getStatus();
        if (status != TournamentStatus.OPEN && status != TournamentStatus.IN_PROGRESS) {
            throw new ConflictException("Matches can only be scheduled while the tournament is OPEN or IN_PROGRESS"
                    + " (status: " + status + ")");
        }
        if (date.isBefore(tournament.getStartDate()) || date.isAfter(tournament.getEndDate())) {
            throw new BadRequestException("The match date must be between " + tournament.getStartDate()
                    + " and " + tournament.getEndDate());
        }
    }

    // Rule 5
    private void requireApproved(Tournament tournament, Team team) {
        if (!registrationService.isApproved(tournament.getId(), team.getId())) {
            throw new ConflictException("'" + team.getTeamName() + "' is not an APPROVED team of '"
                    + tournament.getName() + "'");
        }
    }

    // Rules 6-9 (excludeId: the match being rescheduled, or 0)
    private void checkSlot(Venue venue, LocalDate date, LocalTime start, LocalTime end, Long excludeId,
                           Team home, Team away) {
        if (venue.getStatus() != VenueStatus.APPROVED) {
            throw new ConflictException("The venue '" + venue.getVenueName() + "' is not approved (status: "
                    + venue.getStatus() + ")");
        }
        if (!availabilityService.isWithinAvailability(venue.getId(), date, start, end)) {
            throw new ConflictException("The venue is not available at that time");
        }
        if (!repository.findVenueConflicts(venue.getId(), date, start, end, excludeId, MatchStatus.CANCELLED).isEmpty()) {
            throw new ConflictException("Venue is already reserved during this time.");
        }
        for (Team team : List.of(home, away)) {
            if (repository.countTeamConflicts(team.getId(), date, start, end, excludeId, MatchStatus.CANCELLED) > 0) {
                throw new ConflictException("'" + team.getTeamName() + "' already plays another match at that time");
            }
        }
    }

    private void requireStatus(Match match, MatchStatus expected, String message) {
        if (match.getStatus() != expected) {
            throw new ConflictException(message + " (this one is " + match.getStatus() + ")");
        }
    }

    private void requireInProgress(Tournament tournament) {
        if (tournament.getStatus() != TournamentStatus.IN_PROGRESS) {
            throw new ConflictException("Results can only be entered while the tournament is IN_PROGRESS (status: "
                    + tournament.getStatus() + ")");
        }
    }

    // optimistic locking, step 1: the client must have read the latest version
    // (step 2, a change committed between this check and our UPDATE, is caught by @Version itself)
    private void checkVersion(Match match, Long clientVersion) {
        if (!match.getVersion().equals(clientVersion)) {
            throw new ConflictException("This match was changed by someone else. Reload it and try again.");
        }
    }
}