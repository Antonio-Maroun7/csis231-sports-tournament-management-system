package com.antonio.sportstournament.standing;

import com.antonio.sportstournament.team.Team;
import com.antonio.sportstournament.tournament.Tournament;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Entity mapped to the {@code standings} table. One row is the league-table line of one team in one tournament
 * (games played, won, drawn, lost, points and goal difference). The pair (tournament_id, team_id) is unique,
 * and the database checks that played = won + drawn + lost ({@code ck_standings_played}).
 * <p>
 * matches every time a result is entered or corrected.
 */
@Entity
@Table(name = "standings",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"tournament_id", "team_id"})
        })
@Getter
@Setter
public class Standing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "standing_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(nullable = false)
    private int played = 0;

    @Column(nullable = false)
    private int won = 0;

    @Column(nullable = false)
    private int drawn = 0;

    @Column(nullable = false)
    private int lost = 0;

    @Column(nullable = false)
    private int points = 0;

    @Column(name = "goal_diff", nullable = false)
    private int goalDiff = 0;

    /** Sets every count back to 0 before a recalculation. */
    public void reset() {
        played = 0;
        won = 0;
        drawn = 0;
        lost = 0;
        points = 0;
        goalDiff = 0;
    }

    /**
     * Adds one played match to this line: 3 points for a win, 1 for a draw, 0 for a loss.
     *
     * @param scored   goals this team scored
     * @param conceded goals this team conceded
     */
    public void addResult(int scored, int conceded) {
        played++;
        goalDiff += scored - conceded;
        if (scored > conceded) {
            won++;
            points += 3;
        } else if (scored == conceded) {
            drawn++;
            points += 1;
        } else {
            lost++;
        }
    }
}