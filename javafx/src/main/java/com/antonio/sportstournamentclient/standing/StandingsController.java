package com.antonio.sportstournamentclient.standing;

import com.antonio.sportstournamentclient.core.BackgroundTask;
import com.antonio.sportstournamentclient.core.Formats;
import com.antonio.sportstournamentclient.core.SceneManager;
import com.antonio.sportstournamentclient.core.Session;
import com.antonio.sportstournamentclient.core.Ui;
import com.antonio.sportstournamentclient.standing.dto.StandingResponse;
import com.antonio.sportstournamentclient.tournament.TournamentApi;
import com.antonio.sportstournamentclient.tournament.TournamentStatuses;
import com.antonio.sportstournamentclient.tournament.dto.TournamentResponse;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.io.IOException;
import java.util.function.Function;

/**
 * Tournament Standings View (proposal mockup 19): the league table of the chosen tournament
 * (#, Team, P, W, D, L, GD, Pts), sorted and ranked by the server. Everyone can read it; the table changes
 * only through match results. The tournament's organizer (or an Admin) can also ask the server to rebuild it.
 */
public class StandingsController {
    @FXML private Label subtitleLabel;
    @FXML private ComboBox<TournamentResponse> tournamentCombo;
    @FXML private Button recalculateButton;
    @FXML private TableView<StandingResponse> standingTable;
    @FXML private TableColumn<StandingResponse, String> rankColumn;
    @FXML private TableColumn<StandingResponse, String> teamColumn;
    @FXML private TableColumn<StandingResponse, String> playedColumn;
    @FXML private TableColumn<StandingResponse, String> wonColumn;
    @FXML private TableColumn<StandingResponse, String> drawnColumn;
    @FXML private TableColumn<StandingResponse, String> lostColumn;
    @FXML private TableColumn<StandingResponse, String> goalDiffColumn;
    @FXML private TableColumn<StandingResponse, String> pointsColumn;
    @FXML private Label messageLabel;

    private TournamentResponse tournament;   // the tournament shown

    /** Binds the columns, then loads the tournaments (the last chosen one is shown first). */
    @FXML
    private void initialize() {
        bind(rankColumn, s -> String.valueOf(s.rank()));
        bind(teamColumn, StandingResponse::teamName);
        bind(playedColumn, s -> String.valueOf(s.played()));
        bind(wonColumn, s -> String.valueOf(s.won()));
        bind(drawnColumn, s -> String.valueOf(s.drawn()));
        bind(lostColumn, s -> String.valueOf(s.lost()));
        bind(goalDiffColumn, s -> Formats.signed(s.goalDiff()));
        bind(pointsColumn, s -> String.valueOf(s.points()));

        Ui.displayAs(tournamentCombo, t -> t.name() + " (" + TournamentStatuses.label(t.status()) + ")");
        show(recalculateButton, false);
        tournamentCombo.valueProperty().addListener((obs, old, chosen) -> showTournament(chosen));
        loadTournaments();
    }

    /** "Refresh" button: reloads the table of the shown tournament. */
    @FXML
    private void handleRefresh() {
        if (tournament != null) {
            loadStandings();
        }
    }

    /** "Recalculate" button (organizer or Admin): the server rebuilds the table from the completed matches. */
    @FXML
    private void handleRecalculate() {
        if (tournament == null) {
            return;
        }
        TournamentResponse shown = tournament;
        recalculateButton.setDisable(true);
        Ui.info(messageLabel, "Recalculating...");
        BackgroundTask.run(
                () -> StandingApi.recalculate(shown.id()),
                table -> {
                    recalculateButton.setDisable(false);
                    if (shown == tournament) {
                        standingTable.getItems().setAll(table);
                        Ui.success(messageLabel, "Standings recalculated from the completed matches");
                    }
                },
                error -> {
                    recalculateButton.setDisable(false);
                    Ui.error(messageLabel, error);
                });
    }

    /** "Match Schedule" button: opens the matches of the same tournament. */
    @FXML
    private void handleMatches() {
        try {
            SceneManager.switchScene("match/match-schedule-view.fxml");
        } catch (IOException e) {
            Ui.error(messageLabel, "Could not open the match schedule: " + e.getMessage());
        }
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
        standingTable.getItems().clear();
        if (chosen == null) {
            return;
        }
        Session.setSelectedTournamentId(chosen.id());   // Matches and Tournament Details open the same one
        subtitleLabel.setText(chosen.name());
        show(recalculateButton, Session.canManageTournament(chosen.organizerId()));
        loadStandings();
    }

    private void loadStandings() {
        TournamentResponse shown = tournament;
        Ui.info(messageLabel, "Loading standings...");
        BackgroundTask.run(
                () -> StandingApi.getByTournament(shown.id()),
                table -> {
                    if (shown != tournament) {
                        return;   // another tournament was chosen meanwhile
                    }
                    standingTable.getItems().setAll(table);
                    int played = table.stream().mapToInt(StandingResponse::played).sum() / 2;
                    Ui.info(messageLabel, table.size() + (table.size() == 1 ? " team, " : " teams, ")
                            + played + (played == 1 ? " match played" : " matches played"));
                },
                error -> Ui.error(messageLabel, error));
    }

    // -------- helpers --------

    private static void bind(TableColumn<StandingResponse, String> column, Function<StandingResponse, String> value) {
        column.setCellValueFactory(c -> new SimpleStringProperty(value.apply(c.getValue())));
        column.setSortable(false);   // the server's order (points, GD, wins) is the meaning of the table
    }

    private static void show(Button button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
    }
}
