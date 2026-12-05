package com.antonio.sportstournament.venue;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Data access for the {@code venues} table. Spring Data builds each query from the method name.
 */
public interface VenueRepository extends JpaRepository<Venue, Long> {

    /** All venues, newest first. */
    List<Venue> findAllByOrderByCreatedAtDesc();

    /** Venues with one status (e.g. the PENDING approval queue), newest first. */
    List<Venue> findByStatusOrderByCreatedAtDesc(VenueStatus status);

    /** The venues of one team ("My Venues"), newest first. */
    List<Venue> findByTeamIdOrderByCreatedAtDesc(Long teamId);
}