package com.antonio.sportstournamentclient.venue;

import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

/**
 * Venue statuses as sent by the API, and the colored badge that shows them
 * (PENDING orange, APPROVED green, DISABLED grey, REJECTED red), like the proposal mockups 11 and 15.
 */
public class VenueStatuses {
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String DISABLED = "DISABLED";
    public static final String REJECTED = "REJECTED";

    /** The statuses in the order of the Venue Approval tabs. */
    public static final String[] ALL = {PENDING, APPROVED, DISABLED, REJECTED};

    /**
     * Turns a label into a colored status badge.
     *
     * @param badge  the label to style
     * @param status the venue status
     */
    public static void styleBadge(Label badge, String status) {
        badge.setText(status == null ? "" : status);
        badge.getStyleClass().removeAll("badge", "badge-pending", "badge-approved", "badge-disabled", "badge-rejected");
        badge.getStyleClass().add("badge");
        badge.getStyleClass().add(switch (status == null ? "" : status) {
            case APPROVED -> "badge-approved";
            case DISABLED -> "badge-disabled";
            case REJECTED -> "badge-rejected";
            default -> "badge-pending";
        });
    }

    /**
     * A table cell that shows a venue status as a badge.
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
