package com.antonio.sportstournament.venue;

import com.antonio.sportstournament.team.Team;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Entity mapped to the {@code venues} table (created by Flyway migration V2). One row is a place
 * (name, location, capacity, indoor or outdoor) proposed by a team. It starts PENDING and must be
 * approved by an organizer before matches can be played there.
 * Many venues can belong to one team; the time slots of a venue are {@link VenueAvailability} rows.
 */
@Entity
@Table(name = "venues")
@Getter
@Setter
public class Venue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "venue_id")
    private Long id;

    @Column(name = "venue_name", nullable = false, length = 100)
    private String venueName;

    @Column(nullable = false, length = 150)
    private String location;

    // number of spectators; the database refuses 0 or less (ck_venues_capacity)
    @Column(nullable = false)
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "surface_type", nullable = false, length = 20)
    private SurfaceType surfaceType;

    // the team that proposed the venue; its manager is the venue's owner
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VenueStatus status = VenueStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}