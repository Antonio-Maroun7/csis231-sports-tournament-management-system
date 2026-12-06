package com.antonio.sportstournamentclient.core.layout;

import com.antonio.sportstournamentclient.auth.dto.LoginResponse;
import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.SceneManager;
import com.antonio.sportstournamentclient.core.Session;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.io.IOException;

/**
 * Left navigation bar shared by every screen after login (included with fx:include).
 * Highlights the current page, hides "Users" for non-admins, shows the logged-in user.
 */
public class SidebarController {
    @FXML private Button dashboardButton;
    @FXML private Button teamsButton;
    @FXML private Button playersButton;
    @FXML private Button tournamentsButton;
    @FXML private Button venuesButton;
    @FXML private Button matchesButton;
    @FXML private Button standingsButton;
    @FXML private Button usersButton;
    @FXML private Button securityButton;
    @FXML private Label avatarLabel;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;

    /** Fills the user card (initials, name, role), hides the Users button for non-admins and highlights the current page. */
    @FXML
    private void initialize() {
        LoginResponse user = Session.getCurrentUser();
        if (user != null) {
            avatarLabel.setText(Formats.initials(user.name()));
            userNameLabel.setText(user.name());
            userRoleLabel.setText(Formats.role(user.role()));
        }

        // "Users" is an administrator screen
        boolean admin = Session.isAdmin();
        usersButton.setVisible(admin);
        usersButton.setManaged(admin);

        highlightCurrentPage();
    }

    private void highlightCurrentPage() {
        String view = SceneManager.getCurrentView();
        if (view == null) {
            return;
        }
        if (view.startsWith("dashboard/")) {
            dashboardButton.getStyleClass().add("active");
        } else if (view.startsWith("team/")) {
            teamsButton.getStyleClass().add("active");
        } else if (view.startsWith("player/")) {
            playersButton.getStyleClass().add("active");
        } else if (view.startsWith("tournament/") || view.startsWith("registration/")) {
            tournamentsButton.getStyleClass().add("active");
        } else if (view.startsWith("venue/")) {
            venuesButton.getStyleClass().add("active");
        } else if (view.startsWith("match/")) {
            matchesButton.getStyleClass().add("active");
        } else if (view.startsWith("standing/")) {
            standingsButton.getStyleClass().add("active");
        } else if (view.startsWith("user/")) {
            usersButton.getStyleClass().add("active");
        } else if (view.startsWith("security/")) {
            securityButton.getStyleClass().add("active");
        }
    }

    /** "Dashboard" button: opens the dashboard view. */
    @FXML
    private void handleDashboard() throws IOException {
        SceneManager.switchScene("dashboard/dashboard-view.fxml");
    }

    /** "Teams" button: opens the teams view. */
    @FXML
    private void handleTeams() throws IOException {
        SceneManager.switchScene("team/teams-view.fxml");
    }

    /** "Players" button: opens the players view. */
    @FXML
    private void handlePlayers() throws IOException {
        SceneManager.switchScene("player/players-view.fxml");
    }

    /** "Tournaments" button: opens the tournaments view. */
    @FXML
    private void handleTournaments() throws IOException {
        SceneManager.switchScene("tournament/tournaments-view.fxml");
    }

    /** "Venues" item: opens the Venues view (My Venues for a Team Manager). */
    @FXML
    private void handleVenues() throws IOException {
        SceneManager.switchScene("venue/venues-view.fxml");
    }

    /** "Matches" item: opens the Match Schedule of the last chosen tournament (mockup 16). */
    @FXML
    private void handleMatches() throws IOException {
        SceneManager.switchScene("match/match-schedule-view.fxml");
    }

    /** "Standings" item: opens the league table of the last chosen tournament (mockup 19). */
    @FXML
    private void handleStandings() throws IOException {
        SceneManager.switchScene("standing/standings-view.fxml");
    }

    /** "Users" button (administrators only): opens the users view. */
    @FXML
    private void handleUsers() throws IOException {
        SceneManager.switchScene("user/users-view.fxml");
    }

    /** "Security Settings" button: opens the security (two-factor settings) view. */
    @FXML
    private void handleSecurity() throws IOException {
        SceneManager.switchScene("security/security-view.fxml");
    }

    /** "Logout" button: clears the Session (user and JWT) and returns to the login view. */
    @FXML
    private void handleLogout() throws IOException {
        Session.clear();
        SceneManager.switchScene("auth/login-view.fxml");
    }
}
