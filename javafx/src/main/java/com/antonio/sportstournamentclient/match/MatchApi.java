package com.antonio.sportstournamentclient.match;

import com.antonio.sportstournamentclient.core.ApiClient;
import com.antonio.sportstournamentclient.match.dto.AvailabilityCheckResponse;
import com.antonio.sportstournamentclient.match.dto.MatchRequest;
import com.antonio.sportstournamentclient.match.dto.MatchRescheduleRequest;
import com.antonio.sportstournamentclient.match.dto.MatchResponse;
import com.antonio.sportstournamentclient.match.dto.MatchResultRequest;
import com.fasterxml.jackson.core.type.TypeReference;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Calls the match endpoints of the API. Every method is blocking: call it from {@code BackgroundTask},
 * never on the JavaFX thread. The server checks every scheduling rule and its message is shown as is.
 */
public class MatchApi {

    /**
     * {@code GET /api/tournaments/{tournamentId}/matches}.
     *
     * @param tournamentId the tournament id
     * @return its matches, by date then start time
     */
    public static List<MatchResponse> getByTournament(Long tournamentId) {
        return ApiClient.get("/tournaments/" + tournamentId + "/matches", new TypeReference<List<MatchResponse>>() {
        });
    }

    /**
     * {@code GET /api/teams/{teamId}/matches}.
     *
     * @param teamId the team id
     * @return the team's home and away matches
     */
    public static List<MatchResponse> getByTeam(Long teamId) {
        return ApiClient.get("/teams/" + teamId + "/matches", new TypeReference<List<MatchResponse>>() {
        });
    }

    /**
     * {@code GET /api/matches/{id}}.
     *
     * @param id the match id
     * @return the match
     */
    public static MatchResponse getById(Long id) {
        return ApiClient.get("/matches/" + id, new TypeReference<MatchResponse>() {
        });
    }

    /**
     * {@code GET /api/matches/check}: is the venue free at that time?
     *
     * @param venueId        the venue id
     * @param date           the date
     * @param start          the start time
     * @param end            the end time
     * @param excludeMatchId the match being rescheduled (ignored in the check), or null
     * @return the answer with a message ready to show
     */
    public static AvailabilityCheckResponse check(Long venueId, LocalDate date, LocalTime start, LocalTime end,
                                                  Long excludeMatchId) {
        String path = "/matches/check?venueId=" + venueId + "&date=" + date + "&startTime=" + start
                + "&endTime=" + end + "&excludeMatchId=" + (excludeMatchId == null ? 0 : excludeMatchId);
        return ApiClient.get(path, new TypeReference<AvailabilityCheckResponse>() {
        });
    }

    /**
     * {@code POST /api/tournaments/{tournamentId}/matches} - the tournament's organizer schedules a match.
     *
     * @param tournamentId the tournament id
     * @param request      teams, venue, date and times
     * @return the new SCHEDULED match
     */
    public static MatchResponse schedule(Long tournamentId, MatchRequest request) {
        return ApiClient.post("/tournaments/" + tournamentId + "/matches", request, MatchResponse.class);
    }

    /**
     * {@code PUT /api/matches/{id}} - moves a SCHEDULED match to another venue or time.
     *
     * @param id      the match id
     * @param request the new venue, date, times and the version read
     * @return the rescheduled match
     */
    public static MatchResponse reschedule(Long id, MatchRescheduleRequest request) {
        return ApiClient.put("/matches/" + id, request, MatchResponse.class);
    }

    /**
     * {@code PUT /api/matches/{id}/cancel} - a SCHEDULED match becomes CANCELLED.
     *
     * @param id the match id
     * @return the cancelled match
     */
    public static MatchResponse cancel(Long id) {
        return ApiClient.put("/matches/" + id + "/cancel", MatchResponse.class);
    }

    /**
     * {@code POST /api/matches/{id}/result} - enters the result; the match becomes COMPLETED.
     *
     * @param id      the match id
     * @param request the scores and the version read
     * @return the completed match
     */
    public static MatchResponse enterResult(Long id, MatchResultRequest request) {
        return ApiClient.post("/matches/" + id + "/result", request, MatchResponse.class);
    }

    /**
     * {@code PUT /api/matches/{id}/result} - corrects the result of a COMPLETED match.
     *
     * @param id      the match id
     * @param request the corrected scores and the version read
     * @return the corrected match
     */
    public static MatchResponse correctResult(Long id, MatchResultRequest request) {
        return ApiClient.put("/matches/" + id + "/result", request, MatchResponse.class);
    }
}
