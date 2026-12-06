package com.antonio.sportstournament.match;

import com.antonio.sportstournament.match.dto.MatchRequest;
import com.antonio.sportstournament.match.dto.MatchResponse;
import com.antonio.sportstournament.team.Team;
import com.antonio.sportstournament.tournament.Tournament;
import com.antonio.sportstournament.venue.Venue;
import org.springframework.stereotype.Component;

/**
 * Converts between the {@link Match} entity and its DTOs.
 */
@Component
public class MatchMapper {

    /**
     * Builds a new SCHEDULED match (no scores yet).
     *
     * @param tournament the tournament
     * @param home       the home team
     * @param away       the away team
     * @param venue      the venue
     * @param request    the date and times
     * @return an unsaved Match
     */
    public Match toEntity(Tournament tournament, Team home, Team away, Venue venue, MatchRequest request) {
        Match match = new Match();
        match.setTournament(tournament);
        match.setHomeTeam(home);
        match.setAwayTeam(away);
        match.setVenue(venue);
        match.setMatchDate(request.matchDate());
        match.setStartTime(request.startTime());
        match.setEndTime(request.endTime());
        match.setStatus(MatchStatus.SCHEDULED);
        return match;
    }

    /**
     * Converts a match to the JSON sent to clients, with the names of its tournament, teams and venue.
     *
     * @param match the entity (its tournament, teams and venue must be loadable)
     * @return the response DTO
     */
    public MatchResponse toResponse(Match match) {
        Tournament tournament = match.getTournament();
        Venue venue = match.getVenue();
        return new MatchResponse(
                match.getId(),
                tournament.getId(),
                tournament.getName(),
                tournament.getOrganizer().getId(),
                match.getHomeTeam().getId(),
                match.getHomeTeam().getTeamName(),
                match.getAwayTeam().getId(),
                match.getAwayTeam().getTeamName(),
                venue.getId(),
                venue.getVenueName(),
                venue.getLocation(),
                match.getMatchDate(),
                match.getStartTime(),
                match.getEndTime(),
                match.getHomeScore(),
                match.getAwayScore(),
                match.getStatus(),
                match.getVersion()
        );
    }
}