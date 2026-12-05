package com.antonio.sportstournament.venue;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Entity mapped to the {@code venue_availability} table. One row is a time window (a date, a start time
 * and an end time) during which its {@link Venue} can be booked for matches.
 * The database refuses an end before the start ({@code ck_va_times}) and two overlapping windows of the
 * same venue ({@code ex_va_no_overlap}); deleting the venue deletes its windows (ON DELETE CASCADE).
 */
@Entity
@Table(name = "venue_availability")
@Getter
@Setter
public class VenueAvailability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "availability_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "available_date", nullable = false)
    private LocalDate availableDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;
}