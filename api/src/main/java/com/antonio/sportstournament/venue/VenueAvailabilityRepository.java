package com.antonio.sportstournament.venue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Data access for the {@code venue_availability} table.
 */
public interface VenueAvailabilityRepository extends JpaRepository<VenueAvailability, Long> {

    /** The windows of one venue, by date then start time. */
    List<VenueAvailability> findByVenueIdOrderByAvailableDateAscStartTimeAsc(Long venueId);

    /**
     * Counts the windows of a venue on a date that overlap {@code [start, end)}, ignoring the window
     * {@code excludeId} (the one being edited; pass 0 when creating, ids start at 1).
     * Two windows overlap when each one starts before the other ends.
     */
    @Query("""
            select count(a) from VenueAvailability a
            where a.venue.id = :venueId
              and a.availableDate = :date
              and a.startTime < :end
              and :start < a.endTime
              and a.id <> :excludeId
            """)
    long countOverlapping(@Param("venueId") Long venueId,
                          @Param("date") LocalDate date,
                          @Param("start") LocalTime start,
                          @Param("end") LocalTime end,
                          @Param("excludeId") Long excludeId);

    /**
     * Counts the windows of a venue on a date that fully contain {@code [start, end)}
     * (window.start &lt;= start and end &lt;= window.end). Used when a match is scheduled.
     */
    @Query("""
            select count(a) from VenueAvailability a
            where a.venue.id = :venueId
              and a.availableDate = :date
              and a.startTime <= :start
              and a.endTime >= :end
            """)
    long countContaining(@Param("venueId") Long venueId,
                         @Param("date") LocalDate date,
                         @Param("start") LocalTime start,
                         @Param("end") LocalTime end);
}