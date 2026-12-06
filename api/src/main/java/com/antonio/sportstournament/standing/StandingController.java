package com.antonio.sportstournament.standing;

import com.antonio.sportstournament.security.CurrentUserService;
import com.antonio.sportstournament.standing.dto.StandingResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoints for the league table. Every endpoint needs a valid JWT (401 otherwise).
 * <pre>
 *   GET  /api/tournaments/{tournamentId}/standings               the table (any logged-in user)
 *   POST /api/tournaments/{tournamentId}/standings/recalculate   rebuild it (the organizer or an ADMIN)
 * </pre>
 * There is no endpoint to edit a line: the table only changes through match results.
 */
@RestController
@RequestMapping("/api/tournaments/{tournamentId}/standings")
public class StandingController {
    private final StandingService service;
    private final CurrentUserService currentUserService;

    public StandingController(StandingService service, CurrentUserService currentUserService) {
        this.service = service;
        this.currentUserService = currentUserService;
    }

    /**
     * {@code GET /api/tournaments/{tournamentId}/standings} - any logged-in user. Status 200; 404 unknown tournament.
     *
     * @param tournamentId the tournament id
     * @return the table, first place first
     */
    @GetMapping
    public List<StandingResponse> findByTournament(@PathVariable Long tournamentId) {
        return service.findByTournament(tournamentId);
    }

    /**
     * {@code POST /api/tournaments/{tournamentId}/standings/recalculate} - the tournament's ORGANIZER or an ADMIN.
     * Status 200; 403 not the organizer, 404 unknown tournament.
     *
     * @param tournamentId   the tournament id
     * @param authentication the logged-in caller
     * @return the rebuilt table
     */
    @PostMapping("/recalculate")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public List<StandingResponse> recalculate(@PathVariable Long tournamentId, Authentication authentication) {
        return service.recalculate(currentUserService.require(authentication), tournamentId);
    }
}