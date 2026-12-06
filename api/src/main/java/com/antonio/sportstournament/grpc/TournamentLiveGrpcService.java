package com.antonio.sportstournament.grpc;

import com.antonio.sportstournament.grpc.proto.AvailabilityCheckReply;
import com.antonio.sportstournament.grpc.proto.AvailabilityCheckRequest;
import com.antonio.sportstournament.grpc.proto.Empty;
import com.antonio.sportstournament.grpc.proto.MatchEvent;
import com.antonio.sportstournament.grpc.proto.MatchList;
import com.antonio.sportstournament.grpc.proto.StandingList;
import com.antonio.sportstournament.grpc.proto.TournamentLiveServiceGrpc;
import com.antonio.sportstournament.grpc.proto.TournamentRef;
import com.antonio.sportstournament.grpc.proto.VenueList;
import com.antonio.sportstournament.match.MatchService;
import com.antonio.sportstournament.standing.StandingService;
import com.antonio.sportstournament.venue.VenueService;
import com.antonio.sportstournament.venue.VenueStatus;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Exposes read-only live tournament RPCs by delegating rules and lookup to existing feature services.
 */
@GrpcService
public class TournamentLiveGrpcService extends TournamentLiveServiceGrpc.TournamentLiveServiceImplBase {
    private final VenueService venueService;
    private final MatchService matchService;
    private final StandingService standingService;
    private final MatchEventBroadcaster eventBroadcaster;
    private final GrpcMapper mapper;

    /**
     * Creates the RPC adapter with the existing feature services.
     *
     * @param venueService reads approved venues
     * @param matchService supplies match and availability rules
     * @param standingService supplies the ranked standings
     * @param eventBroadcaster manages live match subscribers
     * @param mapper converts feature DTOs to protobuf messages
     */
    public TournamentLiveGrpcService(VenueService venueService, MatchService matchService,
                                     StandingService standingService, MatchEventBroadcaster eventBroadcaster,
                                     GrpcMapper mapper) {
        this.venueService = venueService;
        this.matchService = matchService;
        this.standingService = standingService;
        this.eventBroadcaster = eventBroadcaster;
        this.mapper = mapper;
    }

    /**
     * Lists only venues approved to host matches.
     *
     * @param request the empty request
     * @param responseObserver the unary response observer
     */
    @Override
    public void listApprovedVenues(Empty request, StreamObserver<VenueList> responseObserver) {
        VenueList response = VenueList.newBuilder()
                .addAllVenues(venueService.findAll(VenueStatus.APPROVED).stream().map(mapper::toProto).toList())
                .build();
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    /**
     * Checks a venue slot by calling the existing match scheduling rule service.
     *
     * @param request the venue, date, time range and optional excluded match
     * @param responseObserver the unary response observer
     */
    @Override
    public void checkVenueAvailability(AvailabilityCheckRequest request,
                                      StreamObserver<AvailabilityCheckReply> responseObserver) {
        AvailabilityCheckReply response = mapper.toProto(matchService.checkAvailability(
                request.getVenueId(),
                LocalDate.parse(request.getDate()),
                LocalTime.parse(request.getStartTime()),
                LocalTime.parse(request.getEndTime()),
                request.getExcludeMatchId()));
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    /**
     * Lists the matches of a tournament in the existing date/time order.
     *
     * @param request the tournament identifier
     * @param responseObserver the unary response observer
     */
    @Override
    public void listMatches(TournamentRef request, StreamObserver<MatchList> responseObserver) {
        MatchList response = MatchList.newBuilder()
                .addAllMatches(matchService.findByTournament(request.getTournamentId()).stream()
                        .map(mapper::toProto).toList())
                .build();
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    /**
     * Returns the existing ranked standings for a tournament.
     *
     * @param request the tournament identifier
     * @param responseObserver the unary response observer
     */
    @Override
    public void getStandings(TournamentRef request, StreamObserver<StandingList> responseObserver) {
        StandingList response = StandingList.newBuilder()
                .addAllStandings(standingService.findByTournament(request.getTournamentId()).stream()
                        .map(mapper::toProto).toList())
                .build();
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    /**
     * Subscribes to match changes for one tournament until the client cancels the stream.
     *
     * @param request the tournament identifier
     * @param responseObserver the server-streaming response observer
     */
    @Override
    public void watchMatches(TournamentRef request, StreamObserver<MatchEvent> responseObserver) {
        eventBroadcaster.subscribe(request.getTournamentId(), responseObserver);
    }
}
