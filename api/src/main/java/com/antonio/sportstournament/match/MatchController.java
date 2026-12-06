package com.antonio.sportstournament.match;

import com.antonio.sportstournament.match.dto.AvailabilityCheckResponse;
import com.antonio.sportstournament.match.dto.MatchRequest;
import com.antonio.sportstournament.match.dto.MatchRescheduleRequest;
import com.antonio.sportstournament.match.dto.MatchResponse;
import com.antonio.sportstournament.match.dto.MatchResultRequest;
import com.antonio.sportstournament.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * REST endpoints for matches (base path {@code /api}). Every endpoint needs a valid JWT (401 otherwise).
 * Changes are for the tournament's ORGANIZER or an ADMIN ({@code @PreAuthorize} + ownership in the service).
 * <pre>
 *   GET  /api/tournaments/{tournamentId}/matches   a tournament's matches (any logged-in user)
 *   GET  /api/teams/{teamId}/matches               a team's matches (any logged-in user)
 *   GET  /api/matches/{id}                         one match (any logged-in user)
 *   GET  /api/matches/check?venueId=1&amp;date=2026-12-20&amp;startTime=18:00&amp;endTime=19:30[&amp;excludeMatchId=5]
 *                                                  is the venue free? (any logged-in user)
 *   POST /api/tournaments/{tournamentId}/matches   schedule a match, 201
 *   PUT  /api/matches/{id}                         reschedule a SCHEDULED match
 *   PUT  /api/matches/{id}/cancel                  cancel a SCHEDULED match
 *   POST /api/matches/{id}/result                  enter the result of a SCHEDULED match
 *   PUT  /api/matches/{id}/result                  correct the result of a COMPLETED match
 * </pre>
 */
@RestController
@RequestMapping("/api")
public class MatchController {
    private final MatchService service;
    private final CurrentUserService currentUserService;

    public MatchController(MatchService service, CurrentUserService currentUserService) {
        this.service = service;
        this.currentUserService = currentUserService;
    }

    /**
     * {@code GET /api/tournaments/{tournamentId}/matches} - any logged-in user. Status 200; 404 unknown tournament.
     *
     * @param tournamentId the tournament id
     * @return its matches, by date then start time
     */
    @GetMapping("/tournaments/{tournamentId}/matches")
    public List<MatchResponse> findByTournament(@PathVariable Long tournamentId) {
        return service.findByTournament(tournamentId);
    }

    /**
     * {@code GET /api/teams/{teamId}/matches} - any logged-in user. Status 200; 404 unknown team.
     *
     * @param teamId the team id
     * @return the team's matches, home and away
     */
    @GetMapping("/teams/{teamId}/matches")
    public List<MatchResponse> findByTeam(@PathVariable Long teamId) {
        return service.findByTeam(teamId);
    }

    /**
     * {@code GET /api/matches/check} - any logged-in user. Always 200 (404 unknown venue): {@code available}
     * says whether the venue is approved, open and free; {@code message} says why not.
     *
     * @param venueId        the venue id
     * @param date           the date, e.g. 2026-12-20
     * @param startTime      the start time, e.g. 18:00
     * @param endTime        the end time, e.g. 19:30
     * @param excludeMatchId a match to ignore (when rescheduling it); 0 by default
     * @return the availability answer
     */
    @GetMapping("/matches/check")
    public AvailabilityCheckResponse check(@RequestParam Long venueId,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
                                           @RequestParam(defaultValue = "0") Long excludeMatchId) {
        return service.checkAvailability(venueId, date, startTime, endTime, excludeMatchId);
    }

    /**
     * {@code GET /api/matches/{id}} - any logged-in user. Status 200; 404 unknown match.
     *
     * @param id the match id
     * @return the match
     */
    @GetMapping("/matches/{id}")
    public MatchResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    /**
     * {@code POST /api/tournaments/{tournamentId}/matches} - the tournament's ORGANIZER or an ADMIN.
     * Status 201; 400 invalid body / same teams / bad times / date outside the tournament,
     * 403 not the organizer, 404 unknown tournament/team/venue, 409 scheduling rule broken.
     *
     * @param tournamentId   the tournament id
     * @param request        teams, venue, date and times
     * @param authentication the logged-in caller
     * @return the new SCHEDULED match
     */
    @PostMapping("/tournaments/{tournamentId}/matches")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public MatchResponse schedule(@PathVariable Long tournamentId, @Valid @RequestBody MatchRequest request,
                                  Authentication authentication) {
        return service.schedule(currentUserService.require(authentication), tournamentId, request);
    }

    /**
     * {@code PUT /api/matches/{id}} - reschedules a SCHEDULED match. Same errors as scheduling,
     * plus 409 when the version is outdated.
     *
     * @param id             the match id
     * @param request        new venue, date, times and the version read
     * @param authentication the logged-in caller
     * @return the rescheduled match
     */
    @PutMapping("/matches/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public MatchResponse reschedule(@PathVariable Long id, @Valid @RequestBody MatchRescheduleRequest request,
                                    Authentication authentication) {
        return service.reschedule(currentUserService.require(authentication), id, request);
    }

    /**
     * {@code PUT /api/matches/{id}/cancel} - cancels a SCHEDULED match. Status 200; 403, 404, 409 not SCHEDULED.
     *
     * @param id             the match id
     * @param authentication the logged-in caller
     * @return the CANCELLED match
     */
    @PutMapping("/matches/{id}/cancel")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public MatchResponse cancel(@PathVariable Long id, Authentication authentication) {
        return service.cancel(currentUserService.require(authentication), id);
    }

    /**
     * {@code POST /api/matches/{id}/result} - enters the result; the match becomes COMPLETED.
     * Status 200; 400 invalid scores, 403, 404, 409 not SCHEDULED / outdated version / tournament not IN_PROGRESS.
     *
     * @param id             the match id
     * @param request        the scores and the version read
     * @param authentication the logged-in caller
     * @return the COMPLETED match
     */
    @PostMapping("/matches/{id}/result")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public MatchResponse enterResult(@PathVariable Long id, @Valid @RequestBody MatchResultRequest request,
                                     Authentication authentication) {
        return service.enterResult(currentUserService.require(authentication), id, request);
    }

    /**
     * {@code PUT /api/matches/{id}/result} - corrects the result of a COMPLETED match. Same errors as entering.
     *
     * @param id             the match id
     * @param request        the corrected scores and the version read
     * @param authentication the logged-in caller
     * @return the corrected match
     */
    @PutMapping("/matches/{id}/result")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public MatchResponse correctResult(@PathVariable Long id, @Valid @RequestBody MatchResultRequest request,
                                       Authentication authentication) {
        return service.correctResult(currentUserService.require(authentication), id, request);
    }
}