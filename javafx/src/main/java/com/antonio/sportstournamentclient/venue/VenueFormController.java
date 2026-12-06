package com.antonio.sportstournamentclient.venue;

import com.antonio.sportstournamentclient.core.BackgroundTask;
import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.SceneManager;
import com.antonio.sportstournamentclient.core.Session;
import com.antonio.sportstournamentclient.core.Ui;
import com.antonio.sportstournamentclient.team.TeamApi;
import com.antonio.sportstournamentclient.team.dto.TeamResponse;
import com.antonio.sportstournamentclient.venue.dto.AvailabilityRequest;
import com.antonio.sportstournamentclient.venue.dto.AvailabilityResponse;
import com.antonio.sportstournamentclient.venue.dto.VenueRequest;
import com.antonio.sportstournamentclient.venue.dto.VenueResponse;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Register Venue View (proposal mockup 12) and Edit Venue View (mockup 13), one form in two modes:
 * <ul>
 *   <li><b>Register</b> ({@code Session.getSelectedVenueId() == null}): the availability windows are collected
 *       in the table first; "Submit for Approval" creates the PENDING venue, then saves each window.</li>
 *   <li><b>Edit</b>: the details can change only while the venue is PENDING; availability windows are saved
 *       immediately (also for an APPROVED venue, so matches can be scheduled in new slots).</li>
 * </ul>
 * The server checks everything again (owner, status, overlapping windows) and its message is shown here.
 */
public class VenueFormController {
    /** Times offered in the Start/End lists: every 30 minutes from 06:00 to 23:30. */
    private static final List<LocalTime> TIME_CHOICES = timeChoices();

    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private Label lockedLabel;
    @FXML private ComboBox<TeamResponse> teamCombo;
    @FXML private TextField nameField;
    @FXML private TextField locationField;
    @FXML private TextField capacityField;
    @FXML private ComboBox<String> surfaceCombo;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<LocalTime> startCombo;
    @FXML private ComboBox<LocalTime> endCombo;
    @FXML private Button addWindowButton;
    @FXML private Button removeWindowButton;
    @FXML private TableView<AvailabilityResponse> windowTable;
    @FXML private TableColumn<AvailabilityResponse, String> dateColumn;
    @FXML private TableColumn<AvailabilityResponse, String> startColumn;
    @FXML private TableColumn<AvailabilityResponse, String> endColumn;
    @FXML private Button submitButton;
    @FXML private Label messageLabel;

    private Long venueId;   // null = register mode, otherwise the venue being edited

    /** Prepares the fields, then loads the user's teams (register mode) or the venue and its windows (edit mode). */
    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.date(c.getValue().availableDate())));
        startColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.time(c.getValue().startTime())));
        endColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.time(c.getValue().endTime())));

        Ui.displayAs(teamCombo, TeamResponse::teamName);
        surfaceCombo.getItems().setAll("INDOOR", "OUTDOOR");
        surfaceCombo.getSelectionModel().selectFirst();
        Ui.displayAs(surfaceCombo, Formats::label);
        startCombo.getItems().setAll(TIME_CHOICES);
        endCombo.getItems().setAll(TIME_CHOICES);
        Ui.displayAs(startCombo, Formats::time);
        Ui.displayAs(endCombo, Formats::time);
        // capacity: digits only, at most 6 of them
        capacityField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,6}") ? change : null));

        windowTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, window) -> removeWindowButton.setDisable(window == null));
        removeWindowButton.setDisable(true);

        venueId = Session.getSelectedVenueId();
        if (venueId == null) {
            loadTeams();
        } else {
            loadVenue();
        }
    }

    /** "+ Add Availability" button: adds the chosen date and times to the table (saved at once in edit mode). */
    @FXML
    private void handleAddWindow() {
        LocalDate date = datePicker.getValue();
        LocalTime start = startCombo.getValue();
        LocalTime end = endCombo.getValue();
        if (date == null || start == null || end == null) {
            Ui.error(messageLabel, "Choose a date, a start time and an end time");
            return;
        }
        if (date.isBefore(LocalDate.now())) {
            Ui.error(messageLabel, "The date cannot be in the past");
            return;
        }
        if (!end.isAfter(start)) {
            Ui.error(messageLabel, "The end time must be after the start time");
            return;
        }
        if (venueId == null) {
            // register mode: keep it in the table until "Submit for Approval"
            boolean overlaps = windowTable.getItems().stream().anyMatch(w ->
                    w.availableDate().equals(date) && w.startTime().isBefore(end) && start.isBefore(w.endTime()));
            if (overlaps) {
                Ui.error(messageLabel, "This time overlaps another window on " + Formats.date(date));
                return;
            }
            windowTable.getItems().add(new AvailabilityResponse(null, null, null, date, start, end));
            windowTable.getItems().sort(byDateAndStart());
            Ui.info(messageLabel, "Window added. It is saved when you submit the venue.");
            return;
        }
        // edit mode: save now; the server refuses overlapping windows (409)
        addWindowButton.setDisable(true);
        BackgroundTask.run(
                () -> VenueApi.addAvailability(venueId, new AvailabilityRequest(date, start, end)),
                saved -> {
                    addWindowButton.setDisable(false);
                    Ui.success(messageLabel, "Availability added: " + Formats.date(saved.availableDate()) + " "
                            + Formats.time(saved.startTime()) + "-" + Formats.time(saved.endTime()));
                    loadWindows();
                },
                error -> {
                    addWindowButton.setDisable(false);
                    Ui.error(messageLabel, error);
                });
    }

    /** "Remove" button: removes the selected window (deleted on the server at once in edit mode). */
    @FXML
    private void handleRemoveWindow() {
        AvailabilityResponse window = windowTable.getSelectionModel().getSelectedItem();
        if (window == null) {
            return;
        }
        if (window.id() == null) {   // not saved yet (register mode)
            windowTable.getItems().remove(window);
            return;
        }
        BackgroundTask.run(
                () -> {
                    VenueApi.deleteAvailability(window.id());
                    return window;
                },
                removed -> {
                    Ui.success(messageLabel, "Availability removed");
                    loadWindows();
                },
                error -> Ui.error(messageLabel, error));
    }

    /** "Submit for Approval" (register) or "Save Changes" (edit) button. */
    @FXML
    private void handleSubmit() {
        VenueRequest request = readForm();
        if (request == null) {
            return;   // readForm() already showed what is wrong
        }
        submitButton.setDisable(true);
        if (venueId == null) {
            List<AvailabilityResponse> windows = new ArrayList<>(windowTable.getItems());
            Ui.info(messageLabel, "Submitting the venue...");
            BackgroundTask.run(
                    () -> createWithWindows(request, windows),
                    result -> {
                        // continue in edit mode on the new PENDING venue
                        Session.setSelectedVenueId(result.venue().id());
                        venueId = result.venue().id();
                        showVenue(result.venue());
                        loadWindows();
                        if (result.failures().isEmpty()) {
                            Ui.success(messageLabel, "Venue '" + result.venue().venueName()
                                    + "' submitted for approval (PENDING)");
                        } else {
                            Ui.error(messageLabel, "Venue submitted, but some windows were refused: "
                                    + String.join("; ", result.failures()));
                        }
                    },
                    error -> {
                        submitButton.setDisable(false);
                        Ui.error(messageLabel, error);
                    });
        } else {
            BackgroundTask.run(
                    () -> VenueApi.update(venueId, request),
                    updated -> {
                        showVenue(updated);
                        Ui.success(messageLabel, "Changes saved");
                    },
                    error -> {
                        submitButton.setDisable(false);
                        Ui.error(messageLabel, error);
                    });
        }
    }

    /** "Cancel" button: back to Venue Details (edit mode) or to the venue list (register mode). */
    @FXML
    private void handleCancel() {
        try {
            SceneManager.switchScene(venueId == null ? "venue/venues-view.fxml" : "venue/venue-details-view.fxml");
        } catch (IOException e) {
            Ui.error(messageLabel, "Could not go back: " + e.getMessage());
        }
    }

    // -------- loading --------

    // register mode: a Team Manager chooses one of his teams; an Admin any team
    private void loadTeams() {
        Ui.info(messageLabel, "Loading your teams...");
        Long me = Session.getCurrentUser().id();
        boolean admin = Session.isAdmin();
        BackgroundTask.run(
                () -> admin ? TeamApi.getAll() : TeamApi.getByManager(me),
                teams -> {
                    teamCombo.getItems().setAll(teams);
                    if (teams.size() == 1) {
                        teamCombo.getSelectionModel().selectFirst();
                    }
                    if (teams.isEmpty()) {
                        Ui.error(messageLabel, "Create a team first: a venue belongs to a team");
                        submitButton.setDisable(true);
                    } else {
                        Ui.info(messageLabel, "Fill in the venue, add its availability, then submit it for approval");
                    }
                },
                error -> Ui.error(messageLabel, error));
    }

    // edit mode: the venue and its windows
    private void loadVenue() {
        titleLabel.setText("Edit Venue");
        Ui.info(messageLabel, "Loading the venue...");
        BackgroundTask.run(
                () -> VenueApi.getById(venueId),
                loaded -> {
                    showVenue(loaded);
                    loadWindows();
                },
                error -> Ui.error(messageLabel, error));
    }

    private void loadWindows() {
        BackgroundTask.run(
                () -> VenueApi.getAvailability(venueId),
                windows -> windowTable.getItems().setAll(windows),
                error -> Ui.error(messageLabel, error));
    }

    // fills the form with the venue and locks what its status no longer allows to change
    private void showVenue(VenueResponse loaded) {
        titleLabel.setText("Edit Venue");
        subtitleLabel.setText(loaded.venueName() + " - " + loaded.status());
        TeamResponse team = new TeamResponse(loaded.teamId(), loaded.teamName(), loaded.managerId(),
                loaded.managerName(), null);
        teamCombo.getItems().setAll(team);
        teamCombo.getSelectionModel().selectFirst();
        teamCombo.setDisable(true);   // a venue never moves to another team
        nameField.setText(loaded.venueName());
        locationField.setText(loaded.location());
        capacityField.setText(String.valueOf(loaded.capacity()));
        surfaceCombo.getSelectionModel().select(loaded.surfaceType());

        boolean owner = Session.canManageTeam(loaded.managerId());
        boolean pending = VenueStatuses.PENDING.equals(loaded.status());
        boolean windowsOpen = pending || VenueStatuses.APPROVED.equals(loaded.status());

        for (var field : List.of(nameField, locationField, capacityField)) {
            field.setDisable(!owner || !pending);
        }
        surfaceCombo.setDisable(!owner || !pending);
        submitButton.setText("Save Changes");
        submitButton.setDisable(!owner || !pending);
        for (var control : List.of(datePicker, startCombo, endCombo)) {
            control.setDisable(!owner || !windowsOpen);
        }
        addWindowButton.setDisable(!owner || !windowsOpen);
        removeWindowButton.setDisable(true);

        String lock = !owner ? "Only the manager of " + loaded.teamName() + " can change this venue."
                : pending ? null
                : windowsOpen ? "This venue is APPROVED: its details are locked, but you can still manage its availability."
                : "This venue is " + loaded.status() + ": it can no longer be changed.";
        lockedLabel.setText(lock == null ? "" : lock);
        lockedLabel.setVisible(lock != null);
        lockedLabel.setManaged(lock != null);
    }

    // -------- helpers --------

    /** Reads and checks the basic information; shows the problem and returns null if something is wrong. */
    private VenueRequest readForm() {
        TeamResponse team = teamCombo.getValue();
        String name = nameField.getText().trim();
        String location = locationField.getText().trim();
        String capacityText = capacityField.getText().trim();
        if (team == null) {
            Ui.error(messageLabel, "Choose the team that owns the venue");
            return null;
        }
        if (name.isEmpty() || name.length() > 100) {
            Ui.error(messageLabel, "The venue name is required (at most 100 characters)");
            return null;
        }
        if (location.isEmpty() || location.length() > 150) {
            Ui.error(messageLabel, "The location is required (at most 150 characters)");
            return null;
        }
        int capacity = capacityText.isEmpty() ? 0 : Integer.parseInt(capacityText);
        if (capacity < 1 || capacity > 100000) {
            Ui.error(messageLabel, "The capacity must be between 1 and 100000");
            return null;
        }
        return new VenueRequest(team.id(), name, location, capacity, surfaceCombo.getValue());
    }

    /** Runs in the background: creates the venue, then saves each window; refused windows are reported. */
    private static CreateResult createWithWindows(VenueRequest request, List<AvailabilityResponse> windows) {
        VenueResponse created = VenueApi.create(request);
        List<String> failures = new ArrayList<>();
        for (AvailabilityResponse w : windows) {
            try {
                VenueApi.addAvailability(created.id(),
                        new AvailabilityRequest(w.availableDate(), w.startTime(), w.endTime()));
            } catch (RuntimeException e) {
                failures.add(Formats.date(w.availableDate()) + " " + Formats.time(w.startTime()) + ": " + e.getMessage());
            }
        }
        return new CreateResult(created, failures);
    }

    /** The created venue and the windows the server refused. */
    private record CreateResult(VenueResponse venue, List<String> failures) {
    }

    private static Comparator<AvailabilityResponse> byDateAndStart() {
        return Comparator.comparing(AvailabilityResponse::availableDate).thenComparing(AvailabilityResponse::startTime);
    }

    // 36 half-hours: 06:00, 06:30, ... 23:30 (a counter, because LocalTime wraps from 23:30 back to 00:00)
    private static List<LocalTime> timeChoices() {
        List<LocalTime> times = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            times.add(LocalTime.of(6, 0).plusMinutes(30L * i));
        }
        return times;
    }
}
