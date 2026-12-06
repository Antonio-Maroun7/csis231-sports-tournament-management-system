package com.antonio.sportstournamentclient.match;

import com.antonio.sportstournamentclient.core.BackgroundTask;
import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.SceneManager;
import com.antonio.sportstournamentclient.core.Session;
import com.antonio.sportstournamentclient.core.Ui;
import com.antonio.sportstournamentclient.match.dto.AvailabilityCheckResponse;
import com.antonio.sportstournamentclient.match.dto.MatchRequest;
import com.antonio.sportstournamentclient.match.dto.MatchResponse;
import com.antonio.sportstournamentclient.registration.RegistrationApi;
import com.antonio.sportstournamentclient.registration.dto.RegistrationResponse;
import com.antonio.sportstournamentclient.tournament.TournamentApi;
import com.antonio.sportstournamentclient.tournament.TournamentStatuses;
import com.antonio.sportstournamentclient.tournament.dto.TournamentResponse;
import com.antonio.sportstournamentclient.venue.VenueApi;
import com.antonio.sportstournamentclient.venue.VenueStatuses;
import com.antonio.sportstournamentclient.venue.dto.VenueResponse;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Match Schedule View (proposal mockup 16): the matches of the chosen tournament, and for its organizer
 * (or an Admin) the "Schedule New Match" form. The form offers only the tournament's APPROVED teams and the
 * APPROVED venues; "Check &amp; Schedule" first asks the server whether the venue is free
 * ({@code GET /api/matches/check}), then schedules the match. The server checks every rule again
 * (availability window, double booking of the venue or a team) and its message is shown here.
 * Double-click a match to open Match Details.
 */
public class MatchScheduleController {
    @FXML private Label subtitleLabel;
    @FXML private ComboBox<TournamentResponse> tournamentCombo;
    @FXML private Button scheduleButton;
    @FXML private TableView<MatchResponse> matchTable;
    @FXML private TableColumn<MatchResponse, String> dateColumn;
    @FXML private TableColumn<MatchResponse, String> timeColumn;
    @FXML private TableColumn<MatchResponse, String> homeColumn;
    @FXML private TableColumn<MatchResponse, String> awayColumn;
    @FXML private TableColumn<MatchResponse, String> venueColumn;
    @FXML private TableColumn<MatchResponse, String> scoreColumn;
    @FXML private TableColumn<MatchResponse, String> statusColumn;
    @FXML private Label messageLabel;
    @FXML private VBox scheduleCard;
    @FXML private Label lockedLabel;
    @FXML private ComboBox<RegistrationResponse> homeCombo;
    @FXML private ComboBox<RegistrationResponse> awayCombo;
    @FXML private ComboBox<VenueResponse> venueCombo;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<LocalTime> startCombo;
    @FXML private ComboBox<LocalTime> endCombo;
    @FXML private Label checkLabel;
    @FXML private Button checkButton;
    @FXML private Button submitButton;

    private TournamentResponse tournament;   // the tournament shown

    /** Binds the table and the form, then loads the tournaments (the last chosen one is shown first). */
    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.date(c.getValue().matchDate())));
        timeColumn.setCellValueFactory(c -> new SimpleStringProperty(MatchStatuses.slot(c.getValue())));
        homeColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().homeTeamName()));
        awayColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().awayTeamName()));
        venueColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().venueName()));
        scoreColumn.setCellValueFactory(c -> new SimpleStringProperty(MatchStatuses.score(c.getValue())));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status()));
        statusColumn.setCellFactory(column -> new MatchStatuses.BadgeCell<>());
        matchTable.setRowFactory(table -> {
            TableRow<MatchResponse> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openDetails(row.getItem());
                }
            });
            return row;
        });

        Ui.displayAs(tournamentCombo, t -> t.name() + " (" + TournamentStatuses.label(t.status()) + ")");
        Ui.displayAs(homeCombo, RegistrationResponse::teamName);
        Ui.displayAs(awayCombo, RegistrationResponse::teamName);
        Ui.displayAs(venueCombo, v -> v.venueName() + " - " + v.location());
        startCombo.getItems().setAll(Formats.timeChoices());
        endCombo.getItems().setAll(Formats.timeChoices());
        Ui.displayAs(startCombo, Formats::time);
        Ui.displayAs(endCombo, Formats::time);
        datePicker.setEditable(false);   // pick from the calendar: a typed date is only committed on focus loss
        // a new choice makes the last availability answer outdated
        for (ComboBox<?> combo : List.of(venueCombo, startCombo, endCombo)) {
            combo.valueProperty().addListener((obs, old, value) -> checkLabel.setText(""));
        }
        datePicker.valueProperty().addListener((obs, old, value) -> checkLabel.setText(""));

        show(scheduleCard, false);
        show(scheduleButton, false);
        tournamentCombo.valueProperty().addListener((obs, old, chosen) -> showTournament(chosen));
        loadTournaments();
    }

    /** "Refresh" button: reloads the matches of the shown tournament. */
    @FXML
    private void handleRefresh() {
        if (tournament != null) {
            loadMatches();
        }
    }

    /** "+ Schedule Match" button: moves the cursor to the form (the form is always below the table). */
    @FXML
    private void handleScheduleShortcut() {
        homeCombo.requestFocus();
        Ui.info(checkLabel, "Choose the teams, the venue, the date and the time, then press Check & Schedule");
    }

    /** "Open Details" button: shows the selected match (mockup 17). */
    @FXML
    private void handleOpenDetails() {
        MatchResponse match = matchTable.getSelectionModel().getSelectedItem();
        if (match == null) {
            Ui.error(messageLabel, "Select a match first");
            return;
        }
        openDetails(match);
    }

    /** "Standings" button: opens the league table of the same tournament (mockup 19). */
    @FXML
    private void handleStandings() {
        try {
            SceneManager.switchScene("standing/standings-view.fxml");
        } catch (IOException e) {
            Ui.error(messageLabel, "Could not open the standings: " + e.getMessage());
        }
    }

    /** "Check Availability" button: asks the server whether the venue is free at that time. */
    @FXML
    private void handleCheck() {
        MatchRequest request = readForm();
        if (request == null) {
            return;
        }
        Ui.info(checkLabel, "Checking the venue...");
        BackgroundTask.run(
                () -> MatchApi.check(request.venueId(), request.matchDate(), request.startTime(), request.endTime(), null),
                this::showCheck,
                error -> Ui.error(checkLabel, error));
    }

    /** "Check &amp; Schedule" button: checks the venue, then schedules the match if it is free. */
    @FXML
    private void handleSchedule() {
        MatchRequest request = readForm();
        if (request == null) {
            return;
        }
        Long tournamentId = tournament.id();
        setFormBusy(true);
        Ui.info(checkLabel, "Checking the venue and scheduling...");
        BackgroundTask.run(
                () -> {
                    AvailabilityCheckResponse check = MatchApi.check(request.venueId(), request.matchDate(),
                            request.startTime(), request.endTime(), null);
                    MatchResponse created = check.available() ? MatchApi.schedule(tournamentId, request) : null;
                    return new ScheduleOutcome(check, created);
                },
                outcome -> {
                    setFormBusy(false);
                    if (outcome.match() == null) {
                        showCheck(outcome.check());
                        return;
                    }
                    MatchResponse m = outcome.match();
                    Ui.success(checkLabel, "Match scheduled: " + m.homeTeamName() + " vs " + m.awayTeamName()
                            + " on " + Formats.date(m.matchDate()) + " at " + Formats.time(m.startTime()));
                    homeCombo.getSelectionModel().clearSelection();
                    awayCombo.getSelectionModel().clearSelection();
                    loadMatches();
                },
                error -> {
                    // e.g. 409 "'Falcons FC' already plays another match at that time"
                    setFormBusy(false);
                    Ui.error(checkLabel, error);
                });
    }

    // -------- loading --------

    private void loadTournaments() {
        Ui.info(messageLabel, "Loading tournaments...");
        BackgroundTask.run(
                TournamentApi::getAll,
                tournaments -> {
                    tournamentCombo.getItems().setAll(tournaments);
                    if (tournaments.isEmpty()) {
                        subtitleLabel.setText("No tournaments yet");
                        Ui.info(messageLabel, "Create a tournament first");
                        return;
                    }
                    Long wanted = Session.getSelectedTournamentId();
                    TournamentResponse first = tournaments.stream()
                            .filter(t -> t.id().equals(wanted))
                            .findFirst()
                            .orElse(tournaments.get(0));
                    tournamentCombo.getSelectionModel().select(first);
                },
                error -> Ui.error(messageLabel, error));
    }

    // a tournament was chosen in the list
    private void showTournament(TournamentResponse chosen) {
        tournament = chosen;
        matchTable.getItems().clear();
        checkLabel.setText("");
        if (chosen == null) {
            return;
        }
        Session.setSelectedTournamentId(chosen.id());
        subtitleLabel.setText(chosen.name() + " - " + Formats.date(chosen.startDate()) + " to "
                + Formats.date(chosen.endDate()));
        loadMatches();
        prepareForm(chosen);
    }

    private void loadMatches() {
        TournamentResponse shown = tournament;
        Ui.info(messageLabel, "Loading matches...");
        BackgroundTask.run(
                () -> MatchApi.getByTournament(shown.id()),
                matches -> {
                    if (shown != tournament) {
                        return;   // another tournament was chosen meanwhile
                    }
                    matchTable.getItems().setAll(matches);
                    Ui.info(messageLabel, matches.size() + (matches.size() == 1 ? " match" : " matches"));
                },
                error -> Ui.error(messageLabel, error));
    }

    // shows the form to the organizer, and fills it with the approved teams and venues
    private void prepareForm(TournamentResponse shown) {
        boolean manageable = Session.canManageTournament(shown.organizerId());
        boolean open = TournamentStatuses.OPEN.equals(shown.status())
                || TournamentStatuses.IN_PROGRESS.equals(shown.status());
        show(scheduleCard, manageable);
        show(scheduleButton, manageable);
        homeCombo.getItems().clear();
        awayCombo.getItems().clear();
        venueCombo.getItems().clear();
        if (!manageable) {
            return;
        }
        if (!open) {
            lock("Matches can be scheduled once the tournament is OPEN or IN_PROGRESS (now: "
                    + TournamentStatuses.label(shown.status()) + ").");
            return;
        }
        lock(null);
        if (datePicker.getValue() == null || !isInTournament(datePicker.getValue())) {
            LocalDate today = LocalDate.now();
            datePicker.setValue(today.isAfter(shown.startDate()) ? today : shown.startDate());
        }
        BackgroundTask.run(
                () -> new FormChoices(
                        RegistrationApi.getByTournament(shown.id()).stream()
                                .filter(r -> "APPROVED".equals(r.status()))
                                .toList(),
                        VenueApi.getAll(VenueStatuses.APPROVED)),
                choices -> {
                    if (shown != tournament) {
                        return;
                    }
                    homeCombo.getItems().setAll(choices.teams());
                    awayCombo.getItems().setAll(choices.teams());
                    venueCombo.getItems().setAll(choices.venues());
                    if (choices.teams().size() < 2) {
                        lock("Approve at least two teams in this tournament before scheduling matches.");
                    } else if (choices.venues().isEmpty()) {
                        lock("There is no APPROVED venue yet. Approve a venue in Venues > Approval Queue first.");
                    }
                },
                error -> Ui.error(checkLabel, error));
    }

    // -------- helpers --------

    /** Reads and checks the form; shows the problem and returns null if something is wrong. */
    private MatchRequest readForm() {
        RegistrationResponse home = homeCombo.getValue();
        RegistrationResponse away = awayCombo.getValue();
        VenueResponse venue = venueCombo.getValue();
        LocalDate date = datePicker.getValue();
        LocalTime start = startCombo.getValue();
        LocalTime end = endCombo.getValue();
        if (tournament == null) {
            Ui.error(checkLabel, "Choose a tournament first");
            return null;
        }
        if (home == null || away == null) {
            Ui.error(checkLabel, "Choose the home team and the away team");
            return null;
        }
        if (home.teamId().equals(away.teamId())) {
            Ui.error(checkLabel, "A team cannot play against itself");
            return null;
        }
        if (venue == null) {
            Ui.error(checkLabel, "Choose a venue");
            return null;
        }
        if (date == null || start == null || end == null) {
            Ui.error(checkLabel, "Choose the date, the start time and the end time");
            return null;
        }
        if (!end.isAfter(start)) {
            Ui.error(checkLabel, "The end time must be after the start time");
            return null;
        }
        if (!isInTournament(date)) {
            Ui.error(checkLabel, "The date must be between " + Formats.date(tournament.startDate()) + " and "
                    + Formats.date(tournament.endDate()));
            return null;
        }
        return new MatchRequest(home.teamId(), away.teamId(), venue.id(), date, start, end);
    }

    private boolean isInTournament(LocalDate date) {
        return !date.isBefore(tournament.startDate()) && !date.isAfter(tournament.endDate());
    }

    private void showCheck(AvailabilityCheckResponse check) {
        if (check.available()) {
            Ui.success(checkLabel, check.message());
        } else {
            Ui.error(checkLabel, check.message());
        }
    }

    // shows why the form cannot be used (or hides the box with null) and disables the form
    private void lock(String reason) {
        lockedLabel.setText(reason == null ? "" : reason);
        show(lockedLabel, reason != null);
        setFormDisabled(reason != null);
        scheduleButton.setDisable(reason != null);
    }

    private void setFormDisabled(boolean disabled) {
        for (Node control : List.of(homeCombo, awayCombo, venueCombo, datePicker, startCombo, endCombo,
                checkButton, submitButton)) {
            control.setDisable(disabled);
        }
    }

    private void setFormBusy(boolean busy) {
        checkButton.setDisable(busy);
        submitButton.setDisable(busy);
    }

    private void openDetails(MatchResponse match) {
        Session.setSelectedMatchId(match.id());
        try {
            SceneManager.switchScene("match/match-details-view.fxml");
        } catch (IOException e) {
            Ui.error(messageLabel, "Could not open the match: " + e.getMessage());
        }
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    /** The approved teams and venues offered by the form. */
    private record FormChoices(List<RegistrationResponse> teams, List<VenueResponse> venues) {
    }

    /** The availability answer, and the new match when the venue was free. */
    private record ScheduleOutcome(AvailabilityCheckResponse check, MatchResponse match) {
    }
}
