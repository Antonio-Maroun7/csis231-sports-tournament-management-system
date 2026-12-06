package com.antonio.sportstournament.match;

import com.antonio.sportstournament.team.Team;
import com.antonio.sportstournament.tournament.Tournament;
import com.antonio.sportstournament.venue.Venue;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Entity mapped to the {@code matches} table. One row is a game of a tournament between a home team and
 * an away team, at a venue, on a date from a start time to an end time, with its scores once played.
 * <p>
 * The database refuses the same team on both sides, an end before the start, negative scores, a COMPLETED
 * match without scores, and two non-cancelled matches overlapping at one venue (exclusion constraint
 * {@code ex_matches_venue_no_overlap}). {@link #version} gives optimistic locking (Flyway V3).
 */
@Entity
@Table(name = "matches")
@Getter
@Setter
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "match_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_team_id", nullable = false)
    private Team homeTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "away_team_id", nullable = false)
    private Team awayTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "match_date", nullable = false)
    private LocalDate matchDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    // null until the result is entered
    @Column(name = "home_score")
    private Integer homeScore;

    @Column(name = "away_score")
    private Integer awayScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MatchStatus status = MatchStatus.SCHEDULED;

    // optimistic locking: Hibernate adds "WHERE version = ?" to every UPDATE and increments it;
    // if another user saved the match in between, the update fails instead of silently overwriting
    @Version
    @Column(nullable = false)
    private Long version;
}