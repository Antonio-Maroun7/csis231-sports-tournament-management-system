package com.antonio.sportstournamentclient.match;

import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.Ui;
import com.antonio.sportstournamentclient.match.dto.MatchResponse;
import com.antonio.sportstournamentclient.tournament.dto.TournamentResponse;
import com.antonio.sportstournamentclient.venue.dto.VenueResponse;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * "Reschedule Match" dialog: a new venue, date, start time and end time for a SCHEDULED match.
 * OK stays disabled until the end is after the start and the date is inside the tournament; the server
 * checks the venue's availability and double bookings when the answer is sent.
 */
public class MatchDialog {

    /** What the dialog returns; the controller adds the match version and sends it. */
    public record RescheduleForm(Long venueId, LocalDate date, LocalTime start, LocalTime end) {
    }

    /**
     * Opens the modal dialog and waits for the answer (call it on the JavaFX thread).
     *
     * @param match      the match to move (its current values are filled in)
     * @param tournament its tournament (the date must be inside it), or null if unknown
     * @param venues     the APPROVED venues to choose from
     * @return the new venue and time, or empty if the user cancelled
     */
    public static Optional<RescheduleForm> askReschedule(MatchResponse match, TournamentResponse tournament,
                                                         List<VenueResponse> venues) {
        Dialog<RescheduleForm> dialog = new Dialog<>();
        dialog.setTitle("Reschedule Match");
        dialog.setHeaderText(match.homeTeamName() + " vs " + match.awayTeamName());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Ui.style(dialog);

        ComboBox<VenueResponse> venueCombo = new ComboBox<>();
        venueCombo.getItems().setAll(venues);
        Ui.displayAs(venueCombo, v -> v.venueName() + " - " + v.location());
        venues.stream().filter(v -> v.id().equals(match.venueId())).findFirst()
                .ifPresent(v -> venueCombo.getSelectionModel().select(v));

        DatePicker datePicker = new DatePicker(match.matchDate());
        datePicker.setEditable(false);
        ComboBox<LocalTime> startCombo = new ComboBox<>();
        ComboBox<LocalTime> endCombo = new ComboBox<>();
        startCombo.getItems().setAll(Formats.timeChoices());
        endCombo.getItems().setAll(Formats.timeChoices());
        Ui.displayAs(startCombo, Formats::time);
        Ui.displayAs(endCombo, Formats::time);
        startCombo.setValue(match.startTime());
        endCombo.setValue(match.endTime());

        String range = tournament == null ? "" : " The date must be between " + Formats.date(tournament.startDate())
                + " and " + Formats.date(tournament.endDate()) + ".";
        Label hintLabel = new Label("The new time must be inside an availability window of the venue." + range);
        hintLabel.getStyleClass().add("page-subtitle");
        hintLabel.setWrapText(true);
        hintLabel.setMaxWidth(360);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.setPadding(new Insets(10, 10, 0, 10));
        form.addRow(0, new Label("Venue"), venueCombo);
        form.addRow(1, new Label("Date"), datePicker);
        form.addRow(2, new Label("Start time"), startCombo);
        form.addRow(3, new Label("End time"), endCombo);
        form.add(hintLabel, 0, 4, 2, 1);
        dialog.getDialogPane().setContent(form);

        Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> !isValid(venueCombo.getValue(), datePicker.getValue(), startCombo.getValue(),
                        endCombo.getValue(), tournament),
                venueCombo.valueProperty(), datePicker.valueProperty(), startCombo.valueProperty(),
                endCombo.valueProperty()));

        dialog.setResultConverter(button -> button == ButtonType.OK
                ? new RescheduleForm(venueCombo.getValue().id(), datePicker.getValue(), startCombo.getValue(),
                endCombo.getValue())
                : null);
        return dialog.showAndWait();
    }

    private static boolean isValid(VenueResponse venue, LocalDate date, LocalTime start, LocalTime end,
                                   TournamentResponse tournament) {
        if (venue == null || date == null || start == null || end == null || !end.isAfter(start)) {
            return false;
        }
        return tournament == null
                || (!date.isBefore(tournament.startDate()) && !date.isAfter(tournament.endDate()));
    }
}
