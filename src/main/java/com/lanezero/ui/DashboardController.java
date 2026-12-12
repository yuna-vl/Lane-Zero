package com.lanezero.ui;

import com.lanezero.db.CurrentPlayer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for the desktop racing main menu dashboard.
 */
public class DashboardController {

    @FXML
    private Label topPlayerLabel;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label creditsLabel;

    @FXML
    private Label statusLabel;

    @FXML
    public void initialize() {
        String name = CurrentPlayer.isLoggedIn() ? CurrentPlayer.getName() : "Driver";
        int credits = CurrentPlayer.isLoggedIn() ? CurrentPlayer.getCredits() : 0;

        topPlayerLabel.setText(name);
        welcomeLabel.setText("Welcome back, " + name);
        creditsLabel.setText(String.format("%,d CR", credits));
        statusLabel.setText("Select a mode below. Use Tab, Enter, or Escape to navigate.");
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
    private void handleSettings() {
        statusLabel.setText("Settings: Coming soon");
    }

    @FXML
    private void handleLogout() {
        CurrentPlayer.clear();
        ScreenManager.getInstance().showLoginWithMessage("You have been logged out.");
    }
}
