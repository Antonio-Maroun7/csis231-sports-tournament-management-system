package com.antonio.sportstournamentclient.match;

import com.antonio.sportstournamentclient.core.BackgroundTask;
import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.SceneManager;
import com.antonio.sportstournamentclient.core.Session;
import com.antonio.sportstournamentclient.core.Ui;
import com.antonio.sportstournamentclient.match.dto.MatchResponse;
import com.antonio.sportstournamentclient.match.dto.MatchResultRequest;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

import java.io.IOException;

/**
 * Enter Match Result View (proposal mockup 18) for the match chosen in Match Details (Session.selectedMatchId).
 * A SCHEDULED match gets its result ({@code POST /api/matches/{id}/result}, it becomes COMPLETED);
 * a COMPLETED match gets a correction ({@code PUT /api/matches/{id}/result}).
 * The match version read here is sent back: if someone else changed the match meanwhile, the server
 * answers 409 and the user reloads instead of overwriting the other change (optimistic locking).
 */
public class MatchResultController {
    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private Label matchupLabel;
    @FXML private Label infoLabel;
    @FXML private Label homeTeamLabel;
    @FXML private Label awayTeamLabel;
    @FXML private TextField homeScoreField;
    @FXML private TextField awayScoreField;
    @FXML private Button saveButton;
    @FXML private Label messageLabel;

    private MatchResponse match;

    /** Accepts only 0-99 in the score boxes, then loads the match. */
    @FXML
    private void initialize() {
        for (TextField field : new TextField[]{homeScoreField, awayScoreField}) {
            field.setTextFormatter(new TextFormatter<String>(change ->
                    change.getControlNewText().matches("\\d{0,2}") ? change : null));
        }
        saveButton.setDisable(true);
        Long matchId = Session.getSelectedMatchId();
        if (matchId == null) {
            Ui.error(messageLabel, "No match selected - go back to the schedule and choose one.");
            return;
        }
        Ui.info(messageLabel, "Loading the match...");
        BackgroundTask.run(
                () -> MatchApi.getById(matchId),
                this::showMatch,
                error -> Ui.error(messageLabel, error));
    }

    /** "Save Result" / "Save Correction" button: sends the scores with the version read, then opens Match Details. */
    @FXML
    private void handleSave() {
        if (match == null) {
            return;
        }
        Integer home = readScore(homeScoreField);
        Integer away = readScore(awayScoreField);
        if (home == null || away == null) {
            Ui.error(messageLabel, "Enter both scores (0 to 99)");
            return;
        }
        boolean correction = MatchStatuses.COMPLETED.equals(match.status());
        MatchResultRequest request = new MatchResultRequest(home, away, match.version());
        saveButton.setDisable(true);
        Ui.info(messageLabel, "Saving the result...");
        BackgroundTask.run(
                () -> correction ? MatchApi.correctResult(match.id(), request) : MatchApi.enterResult(match.id(), request),
                saved -> goToDetails(),
                error -> {
                    // e.g. 409 "This match was changed by someone else. Reload it and try again."
                    saveButton.setDisable(false);
                    Ui.error(messageLabel, error);
                });
    }

    /** "Cancel" button: back to Match Details without saving. */
    @FXML
    private void handleCancel() {
        goToDetails();
    }

    // -------- helpers --------

    private void showMatch(MatchResponse loaded) {
        match = loaded;
        boolean completed = MatchStatuses.COMPLETED.equals(loaded.status());
        boolean scheduled = MatchStatuses.SCHEDULED.equals(loaded.status());
        titleLabel.setText(completed ? "Correct Match Result" : "Enter Match Result");
        subtitleLabel.setText(loaded.tournamentName());
        matchupLabel.setText(loaded.homeTeamName() + "  vs  " + loaded.awayTeamName());
        infoLabel.setText(Formats.date(loaded.matchDate()) + "  •  " + loaded.venueName());
        homeTeamLabel.setText(loaded.homeTeamName());
        awayTeamLabel.setText(loaded.awayTeamName());
        if (completed) {
            homeScoreField.setText(String.valueOf(loaded.homeScore()));
            awayScoreField.setText(String.valueOf(loaded.awayScore()));
            saveButton.setText("Save Correction");
        }
        boolean allowed = Session.canManageTournament(loaded.organizerId()) && (scheduled || completed);
        saveButton.setDisable(!allowed);
        homeScoreField.setDisable(!allowed);
        awayScoreField.setDisable(!allowed);
        if (!allowed) {
            Ui.error(messageLabel, MatchStatuses.CANCELLED.equals(loaded.status())
                    ? "This match was cancelled: it has no result."
                    : "Only the tournament's organizer can enter this result.");
        } else {
            Ui.info(messageLabel, completed ? "Change the scores, then save the correction."
                    : "Enter the final score of each team.");
        }
    }

    private static Integer readScore(TextField field) {
        String text = field.getText().trim();
        return text.isEmpty() ? null : Integer.valueOf(text);
    }

    private void goToDetails() {
        try {
            SceneManager.switchScene("match/match-details-view.fxml");
        } catch (IOException e) {
            Ui.error(messageLabel, "Could not open Match Details: " + e.getMessage());
        }
    }
}
