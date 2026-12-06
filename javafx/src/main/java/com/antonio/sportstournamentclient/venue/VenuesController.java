package com.antonio.sportstournamentclient.venue;

import com.antonio.sportstournamentclient.core.BackgroundTask;
import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.SceneManager;
import com.antonio.sportstournamentclient.core.Session;
import com.antonio.sportstournamentclient.core.Ui;
import com.antonio.sportstournamentclient.venue.dto.VenueResponse;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

import java.io.IOException;
import java.util.List;

/**
 * Venues View (proposal mockup 11). A Team Manager sees "My Venues" (the venues of his teams) and can
 * register, edit and delete them; Organizers and Admins see every venue and open the
 * Approval Queue. Double-click a row to open Venue Details.
 */
public class VenuesController {
    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private Button approvalButton;
    @FXML private Button registerButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private TableView<VenueResponse> venueTable;
    @FXML private TableColumn<VenueResponse, String> nameColumn;
    @FXML private TableColumn<VenueResponse, String> teamColumn;
    @FXML private TableColumn<VenueResponse, String> locationColumn;
    @FXML private TableColumn<VenueResponse, String> capacityColumn;
    @FXML private TableColumn<VenueResponse, String> surfaceColumn;
    @FXML private TableColumn<VenueResponse, String> statusColumn;
    @FXML private Label messageLabel;

    /** Binds the columns, shows the buttons allowed for the role, and loads the venues. */
    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().venueName()));
        teamColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().teamName()));
        locationColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().location()));
        capacityColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().capacity())));
        surfaceColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.label(c.getValue().surfaceType())));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status()));
        statusColumn.setCellFactory(column -> new VenueStatuses.BadgeCell<>());

        // Team Managers (and Admins) register venues; Organizers (and Admins) review them
        show(registerButton, Session.canCreateTeams());
        show(editButton, Session.canCreateTeams());
        show(deleteButton, Session.canCreateTeams());
        show(approvalButton, Session.canReviewVenues());

        if (Session.isTeamManager()) {
            titleLabel.setText("My Venues");
            subtitleLabel.setText("Venues registered by your teams");
        } else {
            subtitleLabel.setText("All venues in the system");
        }

        venueTable.getSelectionModel().selectedItemProperty().addListener((obs, old, venue) -> updateRowButtons(venue));
        updateRowButtons(null);
        venueTable.setRowFactory(table -> {
            TableRow<VenueResponse> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    open("venue/venue-details-view.fxml", row.getItem().id());
                }
            });
            return row;
        });
        loadVenues();
    }

    /** "Refresh" button: reloads the venues (only the user's own venues for a Team Manager). */
    @FXML
    private void loadVenues() {
        Ui.info(messageLabel, "Loading venues...");
        Long me = Session.getCurrentUser().id();
        boolean onlyMine = Session.isTeamManager();
        BackgroundTask.run(
                () -> VenueApi.getAll(null),
                venues -> {
                    List<VenueResponse> shown = onlyMine
                            ? venues.stream().filter(v -> me.equals(v.managerId())).toList()
                            : venues;
                    venueTable.getItems().setAll(shown);
                    Ui.info(messageLabel, shown.size() + (shown.size() == 1 ? " venue" : " venues"));
                },
                error -> Ui.error(messageLabel, error));
    }

    /** "+ Register Venue" button: opens the empty venue form (mockup 12). */
    @FXML
    private void handleRegister() {
        open("venue/venue-form-view.fxml", null);
    }

    /** "Edit" button: opens the venue form for the selected venue (mockup 13). */
    @FXML
    private void handleEdit() {
        VenueResponse venue = venueTable.getSelectionModel().getSelectedItem();
        if (venue != null) {
            open("venue/venue-form-view.fxml", venue.id());
        }
    }

    /** "Delete" button: deletes the selected venue and its windows after a confirmation (409 if a match uses it). */
    @FXML
    private void handleDelete() {
        VenueResponse venue = venueTable.getSelectionModel().getSelectedItem();
        if (venue == null || !Ui.confirm("Delete Venue",
                "Delete the venue '" + venue.venueName() + "' and its availability?")) {
            return;
        }
        BackgroundTask.run(
                () -> {
                    VenueApi.delete(venue.id());
                    return venue;
                },
                deleted -> {
                    Ui.success(messageLabel, "Venue '" + deleted.venueName() + "' deleted");
                    loadVenues();
                },
                error -> Ui.error(messageLabel, error));
    }

    /** "Open Details" button: shows the selected venue (mockup 14). */
    @FXML
    private void handleOpenDetails() {
        VenueResponse venue = venueTable.getSelectionModel().getSelectedItem();
        if (venue == null) {
            Ui.error(messageLabel, "Select a venue first");
            return;
        }
        open("venue/venue-details-view.fxml", venue.id());
    }

    /** "Approval Queue" button (Organizers and Admins): opens Venue Approval (mockup 15). */
    @FXML
    private void handleApprovalQueue() {
        open("venue/venue-approval-view.fxml", null);
    }

    // -------- helpers --------

    // Edit a PENDING venue (all fields) or an APPROVED one (availability only); Delete any venue the user manages
    private void updateRowButtons(VenueResponse venue) {
        boolean manageable = venue != null && Session.canManageTeam(venue.managerId());
        boolean editable = manageable && (VenueStatuses.PENDING.equals(venue.status())
                || VenueStatuses.APPROVED.equals(venue.status()));
        editButton.setDisable(!editable);
        deleteButton.setDisable(!manageable);
    }

    private void open(String view, Long venueId) {
        Session.setSelectedVenueId(venueId);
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
}
