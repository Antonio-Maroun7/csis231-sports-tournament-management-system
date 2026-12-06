package com.antonio.sportstournamentclient.match;

import com.antonio.sportstournamentclient.core.BackgroundTask;
import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.SceneManager;
import com.antonio.sportstournamentclient.core.Session;
import com.antonio.sportstournamentclient.core.Ui;
import com.antonio.sportstournamentclient.match.dto.MatchRescheduleRequest;
import com.antonio.sportstournamentclient.match.dto.MatchResponse;
import com.antonio.sportstournamentclient.tournament.TournamentApi;
import com.antonio.sportstournamentclient.tournament.TournamentStatuses;
import com.antonio.sportstournamentclient.tournament.dto.TournamentResponse;
import com.antonio.sportstournamentclient.venue.VenueApi;
import com.antonio.sportstournamentclient.venue.VenueStatuses;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.io.IOException;
import java.util.List;

/**
 * Match Details View (proposal mockup 17): the two teams, "VS" (or the score once played), the status,
 * date, time, venue and location of the match chosen in the Match Schedule (Session.selectedMatchId).
 * The tournament's organizer (or an Admin) can reschedule or cancel a SCHEDULED match and enter or correct
 * its result while the tournament is IN_PROGRESS; everyone else only reads it.
 */
public class MatchDetailsController {
    @FXML private Label subtitleLabel;
    @FXML private Label tournamentLabel;
    @FXML private Label homeNameLabel;
    @FXML private Label homeLogo;
    @FXML private Label awayNameLabel;
    @FXML private Label awayLogo;
    @FXML private Label centerLabel;
    @FXML private Label statusBadge;
    @FXML private Label dateLabel;
    @FXML private Label timeLabel;
    @FXML private Label venueLabel;
    @FXML private Label locationLabel;
    @FXML private Label hintLabel;
    @FXML private Button cancelMatchButton;
    @FXML private Button rescheduleButton;
    @FXML private Button resultButton;
    @FXML private Label messageLabel;

    private MatchResponse match;
    private TournamentResponse tournament;

    /** Loads the chosen match and its tournament (whose status decides whether a result can be entered). */
    @FXML
    private void initialize() {
        setActionsVisible(false);
        Long matchId = Session.getSelectedMatchId();
        if (matchId == null) {
            Ui.error(messageLabel, "No match selected - go back to the schedule and choose one.");
            return;
        }
        Ui.info(messageLabel, "Loading the match...");
        BackgroundTask.run(
                () -> {
                    MatchResponse loaded = MatchApi.getById(matchId);
                    return new Loaded(loaded, TournamentApi.getById(loaded.tournamentId()));
                },
                loaded -> {
                    tournament = loaded.tournament();
                    showMatch(loaded.match());
                    messageLabel.setText("");
                },
                error -> Ui.error(messageLabel, error));
    }

    /** "Enter Result" / "Correct Result" button: opens the result form (mockup 18). */
    @FXML
    private void handleResult() {
        if (match != null) {
            go("match/match-result-view.fxml");
        }
    }

    /** "Reschedule" button: asks for a new venue and time, then calls PUT /api/matches/{id}. */
    @FXML
    private void handleReschedule() {
        if (match == null) {
            return;
        }
        Ui.info(messageLabel, "Loading the approved venues...");
        BackgroundTask.run(
                () -> VenueApi.getAll(VenueStatuses.APPROVED),
                venues -> {
                    messageLabel.setText("");
                    MatchDialog.askReschedule(match, tournament, venues).ifPresent(form -> {
                        MatchRescheduleRequest request = new MatchRescheduleRequest(form.venueId(), form.date(),
                                form.start(), form.end(), match.version());
                        BackgroundTask.run(
                                () -> MatchApi.reschedule(match.id(), request),
                                updated -> {
                                    showMatch(updated);
                                    Ui.success(messageLabel, "Match moved to " + Formats.date(updated.matchDate())
                                            + " " + MatchStatuses.slot(updated) + " at " + updated.venueName());
                                },
                                // e.g. 409 "Venue is already reserved during this time."
                                error -> Ui.error(messageLabel, error));
                    });
                },
                error -> Ui.error(messageLabel, error));
    }

    /** "Cancel Match" button: after a confirmation, the SCHEDULED match becomes CANCELLED. */
    @FXML
    private void handleCancelMatch() {
        if (match == null || !Ui.confirm("Cancel Match", "Cancel " + match.homeTeamName() + " vs "
                + match.awayTeamName() + " on " + Formats.date(match.matchDate()) + "?")) {
            return;
        }
        BackgroundTask.run(
                () -> MatchApi.cancel(match.id()),
                cancelled -> {
                    showMatch(cancelled);
                    Ui.success(messageLabel, "Match cancelled. The venue is free again at that time.");
                },
                error -> Ui.error(messageLabel, error));
    }

    /** "Back to Schedule" button: returns to the Match Schedule of the same tournament. */
    @FXML
    private void handleBack() {
        go("match/match-schedule-view.fxml");
    }

    // -------- helpers --------

    private void showMatch(MatchResponse shown) {
        match = shown;
        Session.setSelectedTournamentId(shown.tournamentId());   // "Back to Schedule" shows the same tournament
        subtitleLabel.setText(shown.homeTeamName() + " vs " + shown.awayTeamName());
        tournamentLabel.setText(shown.tournamentName());
        homeNameLabel.setText(shown.homeTeamName().toUpperCase());
        awayNameLabel.setText(shown.awayTeamName().toUpperCase());
        homeLogo.setText(Formats.initials(shown.homeTeamName()));
        awayLogo.setText(Formats.initials(shown.awayTeamName()));
        boolean completed = MatchStatuses.COMPLETED.equals(shown.status());
        centerLabel.setText(completed ? MatchStatuses.score(shown) : "VS");
        MatchStatuses.styleBadge(statusBadge, shown.status());
        dateLabel.setText(Formats.date(shown.matchDate()));
        timeLabel.setText(MatchStatuses.slot(shown));
        venueLabel.setText(shown.venueName());
        locationLabel.setText(shown.venueLocation());
        showActions();
    }

    // the buttons follow the server's rules: organizer only; result only while the tournament is IN_PROGRESS
    private void showActions() {
        boolean manageable = Session.canManageTournament(match.organizerId());
        boolean scheduled = MatchStatuses.SCHEDULED.equals(match.status());
        boolean completed = MatchStatuses.COMPLETED.equals(match.status());
        boolean inProgress = tournament != null && TournamentStatuses.IN_PROGRESS.equals(tournament.status());

        show(cancelMatchButton, manageable && scheduled);
        show(rescheduleButton, manageable && scheduled);
        show(resultButton, manageable && (scheduled || completed));
        resultButton.setText(completed ? "Correct Result" : "Enter Result");
        resultButton.setDisable(!inProgress);

        String hint = "";
        if (MatchStatuses.CANCELLED.equals(match.status())) {
            hint = "This match was cancelled.";
        } else if (manageable && !inProgress && tournament != null) {
            hint = "Results can be entered once the tournament is IN_PROGRESS (now: "
                    + TournamentStatuses.label(tournament.status()) + ").";
        } else if (!manageable) {
            hint = "Only the tournament's organizer can change this match.";
        }
        hintLabel.setText(hint);
    }

    private void setActionsVisible(boolean visible) {
        for (Button button : List.of(cancelMatchButton, rescheduleButton, resultButton)) {
            show(button, visible);
        }
    }

    private void go(String view) {
        try {
            SceneManager.switchScene(view);
        } catch (IOException e) {
            Ui.error(messageLabel, "Could not open the screen: " + e.getMessage());
        }
    }

    private static void show(Button button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
    }

    /** The match and its tournament, loaded together in the background. */
    private record Loaded(MatchResponse match, TournamentResponse tournament) {
    }
}
