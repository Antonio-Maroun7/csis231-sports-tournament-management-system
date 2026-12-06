package com.antonio.sportstournamentclient.match;

import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.match.dto.MatchResponse;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

/**
 * Match statuses as sent by the API, and the colored badge that shows them
 * (SCHEDULED blue, COMPLETED green, CANCELLED red), like the proposal mockups 16 and 17.
 */
public class MatchStatuses {
    public static final String SCHEDULED = "SCHEDULED";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";

    /**
     * Turns a label into a colored status badge.
     *
     * @param badge  the label to style
     * @param status the match status
     */
    public static void styleBadge(Label badge, String status) {
        badge.setText(status == null ? "" : status);
        badge.getStyleClass().removeAll("badge", "badge-scheduled", "badge-played", "badge-cancelled");
        badge.getStyleClass().add("badge");
        badge.getStyleClass().add(switch (status == null ? "" : status) {
            case COMPLETED -> "badge-played";
            case CANCELLED -> "badge-cancelled";
            default -> "badge-scheduled";
        });
    }

    /**
     * The score of a played match, e.g. "2 - 1", or "-" before the result is entered.
     *
     * @param match the match
     * @return the score text
     */
    public static String score(MatchResponse match) {
        if (match.homeScore() == null || match.awayScore() == null) {
            return "-";
        }
        return match.homeScore() + " - " + match.awayScore();
    }

    /**
     * The time slot of a match, e.g. "18:00-19:30".
     *
     * @param match the match
     * @return the slot text
     */
    public static String slot(MatchResponse match) {
        return Formats.time(match.startTime()) + "-" + Formats.time(match.endTime());
    }

    /**
     * A table cell that shows a match status as a badge.
     *
     * @param <S> the type of the table rows
     */
    public static class BadgeCell<S> extends TableCell<S, String> {
        private final Label badge = new Label();

        /** Shows the badge for a status, or nothing for an empty row. */
        @Override
        protected void updateItem(String status, boolean empty) {
            super.updateItem(status, empty);
            setText(null);
            if (empty || status == null) {
                setGraphic(null);
            } else {
                styleBadge(badge, status);
                setGraphic(badge);
            }
        }
    }
}
