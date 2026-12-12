package com.lanezero.ui;

import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Standalone JavaFX launcher for testing Member 4 UI screens independently.
 */
public class Launcher extends Application {

    @Override
    public void start(Stage stage) {
        ScreenManager screenManager = ScreenManager.getInstance();
        screenManager.init(stage);
        screenManager.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
