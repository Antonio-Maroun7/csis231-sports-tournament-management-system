package com.antonio.sportstournamentclient.standing;

import com.antonio.sportstournamentclient.core.ApiClient;
import com.antonio.sportstournamentclient.standing.dto.StandingResponse;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.List;

/**
 * Calls the standings endpoints of the API. Every method is blocking: call it from {@code BackgroundTask}.
 */
public class StandingApi {

    /**
     * {@code GET /api/tournaments/{tournamentId}/standings}.
     *
     * @param tournamentId the tournament id
     * @return the table, first place first
     */
    public static List<StandingResponse> getByTournament(Long tournamentId) {
        return ApiClient.get("/tournaments/" + tournamentId + "/standings", new TypeReference<List<StandingResponse>>() {
        });
    }

    /**
     * {@code POST /api/tournaments/{tournamentId}/standings/recalculate} - the organizer (or an Admin)
     * rebuilds the table from the completed matches (no request body).
     *
     * @param tournamentId the tournament id
     * @return the rebuilt table
     */
    public static List<StandingResponse> recalculate(Long tournamentId) {
        StandingResponse[] table = ApiClient.post("/tournaments/" + tournamentId + "/standings/recalculate",
                null, StandingResponse[].class);
        return List.of(table);
    }
}
