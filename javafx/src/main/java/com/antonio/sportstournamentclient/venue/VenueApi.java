package com.antonio.sportstournamentclient.venue;

import com.antonio.sportstournamentclient.core.ApiClient;
import com.antonio.sportstournamentclient.venue.dto.AvailabilityRequest;
import com.antonio.sportstournamentclient.venue.dto.AvailabilityResponse;
import com.antonio.sportstournamentclient.venue.dto.VenueRequest;
import com.antonio.sportstournamentclient.venue.dto.VenueResponse;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.List;

/**
 * Calls the venue endpoints of the API ({@code /api/venues}, {@code /api/availability}).
 * Every method is blocking: call it from {@code BackgroundTask}, never on the JavaFX thread.
 */
public class VenueApi {

    /**
     * {@code GET /api/venues} or {@code GET /api/venues?status=...}.
     *
     * @param status PENDING, APPROVED, DISABLED, REJECTED, or null for all venues
     * @return the venues, newest first
     */
    public static List<VenueResponse> getAll(String status) {
        String path = status == null ? "/venues" : "/venues?status=" + status;
        return ApiClient.get(path, new TypeReference<List<VenueResponse>>() {
        });
    }

    /**
     * {@code GET /api/venues/{id}}.
     *
     * @param id the venue id
     * @return the venue
     */
    public static VenueResponse getById(Long id) {
        return ApiClient.get("/venues/" + id, new TypeReference<VenueResponse>() {
        });
    }

    /**
     * {@code POST /api/venues} - registers a new venue; it starts PENDING.
     *
     * @param request the venue data
     * @return the created venue
     */
    public static VenueResponse create(VenueRequest request) {
        return ApiClient.post("/venues", request, VenueResponse.class);
    }

    /**
     * {@code PUT /api/venues/{id}} - edits a PENDING venue.
     *
     * @param id      the venue id
     * @param request the new data (same teamId)
     * @return the updated venue
     */
    public static VenueResponse update(Long id, VenueRequest request) {
        return ApiClient.put("/venues/" + id, request, VenueResponse.class);
    }

    /**
     * {@code DELETE /api/venues/{id}} - deletes a venue and its availability windows.
     *
     * @param id the venue id
     */
    public static void delete(Long id) {
        ApiClient.delete("/venues/" + id);
    }

    /**
     * {@code PUT /api/venues/{id}/approve} - Organizer/Admin: PENDING or DISABLED becomes APPROVED.
     *
     * @param id the venue id
     * @return the approved venue
     */
    public static VenueResponse approve(Long id) {
        return ApiClient.put("/venues/" + id + "/approve", VenueResponse.class);
    }

    /**
     * {@code PUT /api/venues/{id}/reject} - Organizer/Admin: PENDING becomes REJECTED.
     *
     * @param id the venue id
     * @return the rejected venue
     */
    public static VenueResponse reject(Long id) {
        return ApiClient.put("/venues/" + id + "/reject", VenueResponse.class);
    }

    /**
     * {@code PUT /api/venues/{id}/disable} - Organizer/Admin: APPROVED becomes DISABLED.
     *
     * @param id the venue id
     * @return the disabled venue
     */
    public static VenueResponse disable(Long id) {
        return ApiClient.put("/venues/" + id + "/disable", VenueResponse.class);
    }

    /**
     * {@code GET /api/venues/{venueId}/availability}.
     *
     * @param venueId the venue id
     * @return its windows, by date then start time
     */
    public static List<AvailabilityResponse> getAvailability(Long venueId) {
        return ApiClient.get("/venues/" + venueId + "/availability", new TypeReference<List<AvailabilityResponse>>() {
        });
    }

    /**
     * {@code POST /api/venues/{venueId}/availability} - adds a window (409 if it overlaps another one).
     *
     * @param venueId the venue id
     * @param request the date and times
     * @return the created window
     */
    public static AvailabilityResponse addAvailability(Long venueId, AvailabilityRequest request) {
        return ApiClient.post("/venues/" + venueId + "/availability", request, AvailabilityResponse.class);
    }

    /**
     * {@code DELETE /api/availability/{id}} - removes a window.
     *
     * @param id the window id
     */
    public static void deleteAvailability(Long id) {
        ApiClient.delete("/availability/" + id);
    }
}
