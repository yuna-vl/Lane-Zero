package com.lanezero.car.ui;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.util.Objects;

/**
 * PERSON 2. Controller of /fxml/MainMenu.fxml. Pure navigation: every button asks the
 * {@link NavigationHooks} to open a screen owned by someone (see {@link ScreenIds}).
 *
 * <p>Wiring (after FXMLLoader.load): {@code controller.configure(navigation, player.getUsername())}.</p>
 */
public class MainMenuController {

    @FXML
    private Label welcomeLabel;

    private NavigationHooks navigation;

    public void configure(NavigationHooks navigation, String playerName) {
        this.navigation = Objects.requireNonNull(navigation, "navigation");
        if (welcomeLabel != null) {
            welcomeLabel.setText(playerName == null || playerName.isBlank()
                    ? "Ready to race?" : "Welcome back, " + playerName + "!");
        }
    }

    @FXML
    void onPlay() {
        go(ScreenIds.TRACK_SELECT);
    }

    @FXML
    void onGarage() {
        go(ScreenIds.GARAGE);
    }

    @FXML
    void onLeaderboard() {
        go(ScreenIds.LEADERBOARD);
    }

    @FXML
    void onSettings() {
        go(ScreenIds.SETTINGS);
    }

    @FXML
    void onDashboard() {
        go(ScreenIds.DASHBOARD);
    }

    @FXML
    void onQuit() {
        Platform.exit();
    }

    private void go(String screenId) {
        if (navigation != null) {
            navigation.navigateTo(screenId);
        }
    }
}
