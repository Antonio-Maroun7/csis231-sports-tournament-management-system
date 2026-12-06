package com.antonio.sportstournamentclient.venue;

import com.antonio.sportstournamentclient.core.BackgroundTask;
import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.SceneManager;
import com.antonio.sportstournamentclient.core.Session;
import com.antonio.sportstournamentclient.core.Ui;
import com.antonio.sportstournamentclient.venue.dto.AvailabilityResponse;
import com.antonio.sportstournamentclient.venue.dto.VenueResponse;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Function;

/**
 * Venue Approval View (proposal mockup 15), for Organizers and Admins. Tabs filter the venues by status
 * (Pending, Approved, Disabled, Rejected, each with its count); the card shows the selected venue with its
 * availability and the Approve / Reject / Disable buttons allowed for its status.
 */
public class VenueApprovalController {
    @FXML private ToggleButton pendingTab;
    @FXML private ToggleButton approvedTab;
    @FXML private ToggleButton disabledTab;
    @FXML private ToggleButton rejectedTab;
    @FXML private TableView<VenueResponse> venueTable;
    @FXML private TableColumn<VenueResponse, String> nameColumn;
    @FXML private TableColumn<VenueResponse, String> teamColumn;
    @FXML private VBox detailCard;
    @FXML private Label venueNameLabel;
    @FXML private Label statusBadge;
    @FXML private Label teamLabel;
    @FXML private Label managerLabel;
    @FXML private Label locationLabel;
    @FXML private Label capacityLabel;
    @FXML private Label surfaceLabel;
    @FXML private TableView<AvailabilityResponse> windowTable;
    @FXML private TableColumn<AvailabilityResponse, String> dateColumn;
    @FXML private TableColumn<AvailabilityResponse, String> startColumn;
    @FXML private TableColumn<AvailabilityResponse, String> endColumn;
    @FXML private Button disableButton;
    @FXML private Button rejectButton;
    @FXML private Button approveButton;
    @FXML private Label messageLabel;

    private final ToggleGroup tabs = new ToggleGroup();
    private List<VenueResponse> allVenues = new ArrayList<>();

    /** Sets up the tabs and tables, then loads every venue (only Organizers and Admins may review). */
    @FXML
    private void initialize() {
        for (ToggleButton tab : List.of(pendingTab, approvedTab, disabledTab, rejectedTab)) {
            tab.setToggleGroup(tabs);
        }
        pendingTab.setSelected(true);

        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().venueName()));
        teamColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().teamName()));
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.date(c.getValue().availableDate())));
        startColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.time(c.getValue().startTime())));
        endColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.time(c.getValue().endTime())));
        venueTable.getSelectionModel().selectedItemProperty().addListener((obs, old, venue) -> showVenue(venue));
        showVenue(null);

        if (!Session.canReviewVenues()) {
            Ui.error(messageLabel, "Only Organizers and Administrators review venues");
            return;
        }
        loadVenues();
    }

    /** "Refresh" button: reloads every venue and keeps the current tab. */
    @FXML
    private void loadVenues() {
        Ui.info(messageLabel, "Loading venues...");
        BackgroundTask.run(
                () -> VenueApi.getAll(null),
                venues -> {
                    allVenues = venues;
                    updateTabCounts();
                    showTab();
                    Ui.info(messageLabel, venues.size() + " venues in total");
                },
                error -> Ui.error(messageLabel, error));
    }

    /** A status tab was clicked: lists the venues with that status. */
    @FXML
    private void handleTab() {
        if (tabs.getSelectedToggle() == null) {
            pendingTab.setSelected(true);   // one tab is always selected
        }
        showTab();
    }

    /** "Approve" button: PENDING or DISABLED becomes APPROVED. */
    @FXML
    private void handleApprove() {
        decide(venue -> () -> VenueApi.approve(venue.id()), "approved");
    }

    /** "Reject" button: PENDING becomes REJECTED, after a confirmation. */
    @FXML
    private void handleReject() {
        VenueResponse venue = venueTable.getSelectionModel().getSelectedItem();
        if (venue != null && Ui.confirm("Reject Venue", "Reject '" + venue.venueName() + "'? This cannot be undone.")) {
            decide(v -> () -> VenueApi.reject(v.id()), "rejected");
        }
    }

    /** "Disable" button: APPROVED becomes DISABLED. */
    @FXML
    private void handleDisable() {
        decide(venue -> () -> VenueApi.disable(venue.id()), "disabled");
    }

    /** "Back to Venues" button. */
    @FXML
    private void handleBack() {
        try {
            SceneManager.switchScene("venue/venues-view.fxml");
        } catch (IOException e) {
            Ui.error(messageLabel, "Could not go back: " + e.getMessage());
        }
    }

    // -------- helpers --------

    private String selectedStatus() {
        if (approvedTab.isSelected()) {
            return VenueStatuses.APPROVED;
        }
        if (disabledTab.isSelected()) {
            return VenueStatuses.DISABLED;
        }
        if (rejectedTab.isSelected()) {
            return VenueStatuses.REJECTED;
        }
        return VenueStatuses.PENDING;
    }

    private void showTab() {
        String status = selectedStatus();
        venueTable.getItems().setAll(allVenues.stream().filter(v -> status.equals(v.status())).toList());
        if (!venueTable.getItems().isEmpty()) {
            venueTable.getSelectionModel().selectFirst();
        } else {
            showVenue(null);
        }
    }

    // "Pending (1)", "Approved (3)", ...
    private void updateTabCounts() {
        pendingTab.setText("Pending (" + count(VenueStatuses.PENDING) + ")");
        approvedTab.setText("Approved (" + count(VenueStatuses.APPROVED) + ")");
        disabledTab.setText("Disabled (" + count(VenueStatuses.DISABLED) + ")");
        rejectedTab.setText("Rejected (" + count(VenueStatuses.REJECTED) + ")");
    }

    private long count(String status) {
        return allVenues.stream().filter(v -> status.equals(v.status())).count();
    }

    // fills the card with the selected venue and loads its availability
    private void showVenue(VenueResponse venue) {
        detailCard.setVisible(venue != null);
        if (venue == null) {
            return;
        }
        venueNameLabel.setText(venue.venueName());
        VenueStatuses.styleBadge(statusBadge, venue.status());
        teamLabel.setText(venue.teamName());
        managerLabel.setText(venue.managerName());
        locationLabel.setText(venue.location());
        capacityLabel.setText(String.valueOf(venue.capacity()));
        surfaceLabel.setText(Formats.label(venue.surfaceType()));
        String status = venue.status();
        approveButton.setDisable(!VenueStatuses.PENDING.equals(status) && !VenueStatuses.DISABLED.equals(status));
        rejectButton.setDisable(!VenueStatuses.PENDING.equals(status));
        disableButton.setDisable(!VenueStatuses.APPROVED.equals(status));

        windowTable.getItems().clear();
        BackgroundTask.run(
                () -> VenueApi.getAvailability(venue.id()),
                windows -> windowTable.getItems().setAll(windows),
                error -> Ui.error(messageLabel, error));
    }

    // runs the status change for the selected venue, then reloads (the venue moves to another tab)
    private void decide(Function<VenueResponse, Callable<VenueResponse>> action, String verb) {
        VenueResponse venue = venueTable.getSelectionModel().getSelectedItem();
        if (venue == null) {
            Ui.error(messageLabel, "Select a venue first");
            return;
        }
        BackgroundTask.run(
                action.apply(venue),
                updated -> {
                    loadVenues();
                    Ui.success(messageLabel, "'" + updated.venueName() + "' " + verb);
                },
                error -> Ui.error(messageLabel, error));
    }
}
