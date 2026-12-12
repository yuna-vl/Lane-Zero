package com.lanezero.ui;

import com.lanezero.db.CurrentPlayer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for the player dashboard showing profile info and menu actions.
 */
public class DashboardController {

    @FXML
    private Label playerNameLabel;

    @FXML
    private Label creditsLabel;

    @FXML
    private Label statusLabel;

    @FXML
    public void initialize() {
        String name = CurrentPlayer.isLoggedIn() ? CurrentPlayer.getName() : "Driver";
        int credits = CurrentPlayer.isLoggedIn() ? CurrentPlayer.getCredits() : 0;

        playerNameLabel.setText("Welcome, " + name);
        creditsLabel.setText("Credits: " + credits + " CR");
        statusLabel.setText("Use Tab to navigate, Enter to select, Escape to log out.");
    }

    @FXML
    private void handleRace() {
        statusLabel.setText("Race: Coming soon");
    }

    @FXML
    private void handleGarage() {
        statusLabel.setText("Garage: Coming soon");
    }

    @FXML
    private void handleLeaderboard() {
        statusLabel.setText("Leaderboard: Coming soon");
    }

    @FXML
    private void handleLogout() {
        CurrentPlayer.clear();
        ScreenManager.getInstance().showLoginWithMessage("You have been logged out.");
    }
}
