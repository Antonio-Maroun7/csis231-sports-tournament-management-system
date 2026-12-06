package com.antonio.sportstournamentclient.core;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Display formats shared by the views.
 */
public class Formats {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    /** 2026-10-18T10:25 -> "Oct 18, 2026" */
    public static String date(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE.format(dateTime);
    }

    /** 2026-11-01 -> "Nov 01, 2026" */
    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    /** TEAM_MANAGER -> "Team Manager" */
    public static String role(String role) {
        if (role == null) {
            return "";
        }
        return switch (role) {
            case "ADMIN" -> "Administrator";
            case "ORGANIZER" -> "Organizer";
            case "TEAM_MANAGER" -> "Team Manager";
            default -> role;
        };
    }

    /** "Antonio Maroun" -> "AM" (avatar in the sidebar) */
    public static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    /**
     * Formats a time of day as 24-hour "HH:mm", e.g. "18:30".
     *
     * @param time the time, may be null
     * @return the formatted time, or "" for null
     */
    public static String time(LocalTime time) {
        return time == null ? "" : TIME.format(time);
    }

    /**
     * Turns an enum name into a readable word: "INDOOR" becomes "Indoor", "IN_PROGRESS" becomes "In progress".
     *
     * @param value the enum name, may be null
     * @return the readable text, or "" for null
     */
    public static String label(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String lower = value.replace('_', ' ').toLowerCase(Locale.ENGLISH);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
