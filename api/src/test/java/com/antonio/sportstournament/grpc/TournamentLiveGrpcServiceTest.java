package com.antonio.sportstournament.grpc;

import com.antonio.sportstournament.grpc.proto.Empty;
import com.antonio.sportstournament.grpc.proto.VenueList;
import com.antonio.sportstournament.venue.VenueService;
import com.antonio.sportstournament.venue.VenueStatus;
import com.antonio.sportstournament.venue.dto.VenueResponse;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TournamentLiveGrpcServiceTest {

    @Test
    void listApprovedVenuesReturnsMappedVenueList() {
        VenueService venueService = mock(VenueService.class);
        VenueResponse venue = new VenueResponse(5L, "Central Field", "North", 800,
                com.antonio.sportstournament.venue.SurfaceType.OUTDOOR, 3L, "Falcons",
                7L, "Organizer", VenueStatus.APPROVED, LocalDateTime.parse("2026-01-02T10:00:00"));
        when(venueService.findAll(VenueStatus.APPROVED)).thenReturn(List.of(venue));
        TournamentLiveGrpcService service = new TournamentLiveGrpcService(
                venueService, mock(com.antonio.sportstournament.match.MatchService.class),
                mock(com.antonio.sportstournament.standing.StandingService.class),
                mock(MatchEventBroadcaster.class), new GrpcMapper());
        @SuppressWarnings("unchecked")
        StreamObserver<VenueList> observer = mock(StreamObserver.class);

        service.listApprovedVenues(Empty.getDefaultInstance(), observer);

        verify(observer).onNext(org.mockito.ArgumentMatchers.argThat(reply ->
                reply.getVenuesCount() == 1
                        && reply.getVenues(0).getId() == 5L
                        && reply.getVenues(0).getStatus().equals("APPROVED")));
        verify(observer).onCompleted();
        verify(venueService).findAll(VenueStatus.APPROVED);
    }
}
