package com.antonio.sportstournament.grpc;

import com.antonio.sportstournament.grpc.proto.AvailabilityCheckReply;
import com.antonio.sportstournament.grpc.proto.MatchEvent;
import com.antonio.sportstournament.grpc.proto.Standing;
import com.antonio.sportstournament.grpc.proto.Venue;
import com.antonio.sportstournament.match.MatchChangedEvent;
import com.antonio.sportstournament.match.dto.AvailabilityCheckResponse;
import com.antonio.sportstournament.match.dto.MatchResponse;
import com.antonio.sportstournament.standing.dto.StandingResponse;
import com.antonio.sportstournament.venue.dto.VenueResponse;
import org.springframework.stereotype.Component;

@Component
final class GrpcMapper {

    Venue toProto(VenueResponse response) {
        return Venue.newBuilder()
                .setId(response.id())
                .setVenueName(response.venueName())
                .setLocation(response.location())
                .setCapacity(response.capacity())
                .setSurfaceType(response.surfaceType().name())
                .setTeamId(response.teamId())
                .setTeamName(response.teamName())
                .setManagerId(response.managerId())
                .setManagerName(response.managerName())
                .setStatus(response.status().name())
                .setCreatedAt(response.createdAt().toString())
                .build();
    }

    AvailabilityCheckReply toProto(AvailabilityCheckResponse response) {
        AvailabilityCheckReply.Builder builder = AvailabilityCheckReply.newBuilder()
                .setAvailable(response.available())
                .setReason(response.message());
        if (response.conflictingMatchId() != null) {
            builder.setConflictingMatchId(response.conflictingMatchId());
        }
        return builder.build();
    }

    com.antonio.sportstournament.grpc.proto.Match toProto(MatchResponse response) {
        com.antonio.sportstournament.grpc.proto.Match.Builder builder =
                com.antonio.sportstournament.grpc.proto.Match.newBuilder()
                        .setId(response.id())
                        .setTournamentId(response.tournamentId())
                        .setTournamentName(response.tournamentName())
                        .setOrganizerId(response.organizerId())
                        .setHomeTeamId(response.homeTeamId())
                        .setHomeTeamName(response.homeTeamName())
                        .setAwayTeamId(response.awayTeamId())
                        .setAwayTeamName(response.awayTeamName())
                        .setVenueId(response.venueId())
                        .setVenueName(response.venueName())
                        .setVenueLocation(response.venueLocation())
                        .setMatchDate(response.matchDate().toString())
                        .setStartTime(response.startTime().toString())
                        .setEndTime(response.endTime().toString())
                        .setStatus(response.status().name())
                        .setVersion(response.version());
        if (response.homeScore() != null) {
            builder.setHomeScore(response.homeScore());
        }
        if (response.awayScore() != null) {
            builder.setAwayScore(response.awayScore());
        }
        return builder.build();
    }

    Standing toProto(StandingResponse response) {
        return Standing.newBuilder()
                .setRank(response.rank())
                .setTeamId(response.teamId())
                .setTeamName(response.teamName())
                .setPlayed(response.played())
                .setWon(response.won())
                .setDrawn(response.drawn())
                .setLost(response.lost())
                .setGoalDiff(response.goalDiff())
                .setPoints(response.points())
                .build();
    }

    MatchEvent toProto(MatchChangedEvent event) {
        return MatchEvent.newBuilder()
                .setEventType(event.changeType().name())
                .setMatch(toProto(event.match()))
                .build();
    }
}
