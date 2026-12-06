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

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Venue Details View (proposal mockup 14): the venue's information, its status badge and its availability.
 * The team's manager can Edit or Delete it; Organizers and Admins can Approve, Reject or Disable it
 * (each button is enabled only when the server would accept that status change).
 */
public class VenueDetailsController {
    @FXML private Label subtitleLabel;
    @FXML private Label statusBadge;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Button disableButton;
    @FXML private Button rejectButton;
    @FXML private Button approveButton;
    @FXML private Label nameLabel;
    @FXML private Label locationLabel;
    @FXML private Label surfaceLabel;
    @FXML private Label capacityLabel;
    @FXML private Label teamLabel;
    @FXML private Label createdLabel;
    @FXML private TableView<AvailabilityResponse> windowTable;
    @FXML private TableColumn<AvailabilityResponse, String> dateColumn;
    @FXML private TableColumn<AvailabilityResponse, String> startColumn;
    @FXML private TableColumn<AvailabilityResponse, String> endColumn;
    @FXML private Label messageLabel;

    private Long venueId;

    /** Binds the availability columns and loads the venue chosen in the Venues view. */
    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.date(c.getValue().availableDate())));
        startColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.time(c.getValue().startTime())));
        endColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.time(c.getValue().endTime())));
        for (Button button : List.of(editButton, deleteButton, disableButton, rejectButton, approveButton)) {
            show(button, false);   // shown once we know the venue and the user's role
        }
        venueId = Session.getSelectedVenueId();
        if (venueId == null) {
            Ui.error(messageLabel, "No venue selected");
            return;
        }
        load();
    }

    /** "Edit" button (team's manager): opens the venue form (mockup 13). */
    @FXML
    private void handleEdit() {
        open("venue/venue-form-view.fxml");
    }

    /** "Delete" button (team's manager): deletes the venue after a confirmation, then goes back to the list. */
    @FXML
    private void handleDelete() {
        if (!Ui.confirm("Delete Venue", "Delete this venue and its availability?")) {
            return;
        }
        BackgroundTask.run(
                () -> {
                    VenueApi.delete(venueId);
                    return venueId;
                },
                deleted -> open("venue/venues-view.fxml"),
                error -> Ui.error(messageLabel, error));   // e.g. 409 when a match uses the venue
    }

    /** "Approve" button (Organizer/Admin): PENDING or DISABLED becomes APPROVED. */
    @FXML
    private void handleApprove() {
        decide(() -> VenueApi.approve(venueId), "approved");
    }

    /** "Reject" button (Organizer/Admin): PENDING becomes REJECTED, after a confirmation. */
    @FXML
    private void handleReject() {
        if (Ui.confirm("Reject Venue", "Reject this venue? This cannot be undone.")) {
            decide(() -> VenueApi.reject(venueId), "rejected");
        }
    }

    /** "Disable" button (Organizer/Admin): APPROVED becomes DISABLED; no new matches can be scheduled there. */
    @FXML
    private void handleDisable() {
        decide(() -> VenueApi.disable(venueId), "disabled");
    }

    /** "Back to Venues" button. */
    @FXML
    private void handleBack() {
        open("venue/venues-view.fxml");
    }

    // -------- helpers --------

    private void load() {
        Ui.info(messageLabel, "Loading the venue...");
        BackgroundTask.run(
                () -> new Data(VenueApi.getById(venueId), VenueApi.getAvailability(venueId)),
                data -> {
                    show(data.venue());
                    windowTable.getItems().setAll(data.windows());
                    Ui.info(messageLabel, data.windows().size() + " availability window(s)");
                },
                error -> Ui.error(messageLabel, error));
    }

    private void show(VenueResponse venue) {
        subtitleLabel.setText(venue.venueName());
        VenueStatuses.styleBadge(statusBadge, venue.status());
        nameLabel.setText(venue.venueName());
        locationLabel.setText(venue.location());
        surfaceLabel.setText(Formats.label(venue.surfaceType()));
        capacityLabel.setText(String.valueOf(venue.capacity()));
        teamLabel.setText(venue.teamName());
        createdLabel.setText(Formats.date(venue.createdAt()));

        String status = venue.status();
        boolean owner = Session.canManageTeam(venue.managerId());
        boolean reviewer = Session.canReviewVenues();
        show(editButton, owner);
        show(deleteButton, owner);
        editButton.setDisable(!VenueStatuses.PENDING.equals(status) && !VenueStatuses.APPROVED.equals(status));
        show(approveButton, reviewer);
        show(rejectButton, reviewer);
        show(disableButton, reviewer);
        approveButton.setDisable(!VenueStatuses.PENDING.equals(status) && !VenueStatuses.DISABLED.equals(status));
        rejectButton.setDisable(!VenueStatuses.PENDING.equals(status));
        disableButton.setDisable(!VenueStatuses.APPROVED.equals(status));
    }

    // runs one status change in the background, then shows the new status
    private void decide(Callable<VenueResponse> call, String verb) {
        BackgroundTask.run(
                call,
                venue -> {
                    show(venue);
                    Ui.success(messageLabel, "Venue " + verb);
                },
                error -> Ui.error(messageLabel, error));
    }

    private void open(String view) {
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

    /** The venue and its windows, loaded together in the background. */
    private record Data(VenueResponse venue, List<AvailabilityResponse> windows) {
    }
}
