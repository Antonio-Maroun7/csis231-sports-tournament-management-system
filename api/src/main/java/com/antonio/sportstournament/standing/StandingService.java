package com.antonio.sportstournament.standing;

import com.antonio.sportstournament.exception.ForbiddenException;
import com.antonio.sportstournament.exception.ResourceNotFoundException;
import com.antonio.sportstournament.match.Match;
import com.antonio.sportstournament.match.MatchRepository;
import com.antonio.sportstournament.match.MatchStatus;
import com.antonio.sportstournament.registration.RegistrationService;
import com.antonio.sportstournament.standing.dto.StandingResponse;
import com.antonio.sportstournament.team.Team;
import com.antonio.sportstournament.tournament.Tournament;
import com.antonio.sportstournament.tournament.TournamentService;
import com.antonio.sportstournament.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Business logic for the league table: getStandings() and recalculateStandings().
 * <p>Rules:</p>
 * <ul>
 *   <li>Only COMPLETED matches count: win = 3 points, draw = 1, loss = 0; GD = goals scored - goals conceded.</li>
 *   <li>Every APPROVED team of the tournament has a line, with zeros before its first match.</li>
 *   <li>Order: points, then goal difference, then wins (all descending), then team name.</li>
 *   <li>The table is rebuilt from all COMPLETED matches (not patched by +3/-3), so entering a result,
 *       correcting it or recalculating twice always gives the same, correct table.</li>
 * </ul>
 */
@Service
public class StandingService {
    /** Sort order of the table. */
    private static final Comparator<Standing> TABLE_ORDER = Comparator
            .comparingInt(Standing::getPoints).reversed()
            .thenComparing(Comparator.comparingInt(Standing::getGoalDiff).reversed())
            .thenComparing(Comparator.comparingInt(Standing::getWon).reversed())
            .thenComparing(s -> s.getTeam().getTeamName(), String.CASE_INSENSITIVE_ORDER);

    private final StandingRepository repository;
    private final MatchRepository matchRepository;
    private final TournamentService tournamentService;
    private final RegistrationService registrationService;

    public StandingService(StandingRepository repository, MatchRepository matchRepository,
                           TournamentService tournamentService, RegistrationService registrationService) {
        this.repository = repository;
        this.matchRepository = matchRepository;
        this.tournamentService = tournamentService;
        this.registrationService = registrationService;
    }

    /**
     * getStandings(): the sorted, ranked table of a tournament. Approved teams without a stored line yet
     * are shown with zeros (nothing is written: this is a read-only transaction).
     *
     * @param tournamentId the tournament id
     * @return the table, first place first
     * @throws ResourceNotFoundException if the tournament does not exist
     */
    @Transactional(readOnly = true)
    public List<StandingResponse> findByTournament(Long tournamentId) {
        Tournament tournament = tournamentService.findEntity(tournamentId);
        Map<Long, Standing> lines = new HashMap<>();
        for (Standing standing : repository.findByTournamentId(tournamentId)) {
            lines.put(standing.getTeam().getId(), standing);
        }
        for (Team team : registrationService.findApprovedTeams(tournamentId)) {
            lines.computeIfAbsent(team.getId(), id -> newLine(tournament, team));
        }
        return rank(new ArrayList<>(lines.values()));
    }

    /**
     * recalculateStandings(): rebuilds the table of a tournament from its COMPLETED matches.
     * Called by the match feature after every result entered or corrected, in the same transaction
     * (if saving the standings fails, the result is not saved either).
     *
     * @param tournament the tournament
     */
    @Transactional
    public void recalculate(Tournament tournament) {
        // existing lines keep their id (UPDATE instead of DELETE + INSERT), all counts start again from 0
        Map<Long, Standing> lines = new LinkedHashMap<>();
        for (Standing standing : repository.findByTournamentId(tournament.getId())) {
            standing.reset();
            lines.put(standing.getTeam().getId(), standing);
        }
        for (Team team : registrationService.findApprovedTeams(tournament.getId())) {
            lines.computeIfAbsent(team.getId(), id -> newLine(tournament, team));
        }
        for (Match match : matchRepository.findByTournamentIdAndStatus(tournament.getId(), MatchStatus.COMPLETED)) {
            Standing home = lines.computeIfAbsent(match.getHomeTeam().getId(), id -> newLine(tournament, match.getHomeTeam()));
            Standing away = lines.computeIfAbsent(match.getAwayTeam().getId(), id -> newLine(tournament, match.getAwayTeam()));
            home.addResult(match.getHomeScore(), match.getAwayScore());
            away.addResult(match.getAwayScore(), match.getHomeScore());
        }
        repository.saveAll(lines.values());
    }

    /**
     * {@code POST .../standings/recalculate}: the organizer (or an ADMIN) rebuilds the table by hand,
     * e.g. after fixing data directly in the database.
     *
     * @param caller       the logged-in user
     * @param tournamentId the tournament id
     * @return the new table
     * @throws ResourceNotFoundException if the tournament does not exist
     * @throws ForbiddenException        if the caller does not organize the tournament
     */
    @Transactional
    public List<StandingResponse> recalculate(User caller, Long tournamentId) {
        Tournament tournament = tournamentService.findEntity(tournamentId);
        tournamentService.requireOrganizerOrAdmin(caller, tournament);
        recalculate(tournament);
        return findByTournament(tournamentId);
    }

    // -------- helpers --------

    private static Standing newLine(Tournament tournament, Team team) {
        Standing standing = new Standing();
        standing.setTournament(tournament);
        standing.setTeam(team);
        return standing;
    }

    private static List<StandingResponse> rank(List<Standing> lines) {
        lines.sort(TABLE_ORDER);
        List<StandingResponse> table = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Standing s = lines.get(i);
            table.add(new StandingResponse(i + 1, s.getTeam().getId(), s.getTeam().getTeamName(),
                    s.getPlayed(), s.getWon(), s.getDrawn(), s.getLost(), s.getGoalDiff(), s.getPoints()));
        }
        return table;
    }
}