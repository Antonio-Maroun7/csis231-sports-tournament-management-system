package com.antonio.sportstournament.standing;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Data access for the {@code standings} table.
 */
public interface StandingRepository extends JpaRepository<Standing, Long> {

    /** The lines of a tournament, with their team loaded in the same query (the service sorts them). */
    @EntityGraph(attributePaths = {"team"})
    List<Standing> findByTournamentId(Long tournamentId);
}