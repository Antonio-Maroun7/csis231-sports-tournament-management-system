package com.antonio.sportstournament.match;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Data access for the {@code matches} table. The list queries load the tournament, both teams and the venue
 * in the same SQL query ({@code @EntityGraph}) instead of one extra query per match (no N+1 problem).
 */
public interface MatchRepository extends JpaRepository<Match, Long> {

    /** The matches of a tournament, by date then start time. */
    @EntityGraph(attributePaths = {"tournament", "tournament.organizer", "homeTeam", "awayTeam", "venue"})
    List<Match> findByTournamentIdOrderByMatchDateAscStartTimeAsc(Long tournamentId);

    /** The matches a team plays, at home or away, by date then start time. */
    @EntityGraph(attributePaths = {"tournament", "tournament.organizer", "homeTeam", "awayTeam", "venue"})
    @Query("""
            select m from Match m
            where m.homeTeam.id = :teamId or m.awayTeam.id = :teamId
            order by m.matchDate, m.startTime
            """)
    List<Match> findByTeam(@Param("teamId") Long teamId);

    /**
     * Non-cancelled matches at a venue on a date that overlap {@code [start, end)}, except match
     * {@code excludeId} (the one being rescheduled; 0 when scheduling a new match).
     */
    @Query("""
            select m from Match m
            where m.venue.id = :venueId
              and m.matchDate = :date
              and m.status <> :cancelled
              and m.startTime < :end
              and :start < m.endTime
              and m.id <> :excludeId
            """)
    List<Match> findVenueConflicts(@Param("venueId") Long venueId,
                                   @Param("date") LocalDate date,
                                   @Param("start") LocalTime start,
                                   @Param("end") LocalTime end,
                                   @Param("excludeId") Long excludeId,
                                   @Param("cancelled") MatchStatus cancelled);

    /** Counts the non-cancelled matches of a team (home or away) on a date that overlap {@code [start, end)}. */
    @Query("""
            select count(m) from Match m
            where (m.homeTeam.id = :teamId or m.awayTeam.id = :teamId)
              and m.matchDate = :date
              and m.status <> :cancelled
              and m.startTime < :end
              and :start < m.endTime
              and m.id <> :excludeId
            """)
    long countTeamConflicts(@Param("teamId") Long teamId,
                            @Param("date") LocalDate date,
                            @Param("start") LocalTime start,
                            @Param("end") LocalTime end,
                            @Param("excludeId") Long excludeId,
                            @Param("cancelled") MatchStatus cancelled);

    /** All COMPLETED matches of a tournament (used by the standings in Step 11). */
    List<Match> findByTournamentIdAndStatus(Long tournamentId, MatchStatus status);
}