package com.lanezero.ui;

import com.lanezero.db.CurrentPlayer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * Singleton that switches FXML screens inside one Stage and wires keyboard navigation.
 */
public final class ScreenManager {

    public static final String LOGIN_FXML = "/fxml/login.fxml";
    public static final String REGISTER_FXML = "/fxml/register.fxml";
    public static final String DASHBOARD_FXML = "/fxml/dashboard.fxml";

    private static final double DEFAULT_WIDTH = 1024;
    private static final double DEFAULT_HEIGHT = 680;

    private static ScreenManager instance;

    private Stage stage;
    private Scene scene;
    private String currentScreen;
    private String pendingLoginMessage;

    private ScreenManager() {
    }

    public static synchronized ScreenManager getInstance() {
        if (instance == null) {
            instance = new ScreenManager();
        }
        return instance;
    }

    /**
     * Binds the primary Stage once at application startup.
     */
    public void init(Stage primaryStage) {
        this.stage = primaryStage;
        this.stage.setTitle("Lane Zero");
        this.stage.setMinWidth(820);
        this.stage.setMinHeight(560);
    }

    public void showLogin() {
        showScreen(LOGIN_FXML);
    }

    public void showLoginWithMessage(String message) {
        this.pendingLoginMessage = message;
        showScreen(LOGIN_FXML);
    }

    public void showRegister() {
        showScreen(REGISTER_FXML);
    }

    public void showDashboard() {
        showScreen(DASHBOARD_FXML);
    }

    /**
     * Consumes a one-time status message meant for the login screen after registration.
     */
    public String consumePendingLoginMessage() {
        String message = pendingLoginMessage;
        pendingLoginMessage = null;
        return message;
    }

    /**
     * Loads the given FXML file and displays it in the managed Stage.
     */
    public void showScreen(String fxmlPath) {
        if (stage == null) {
            throw new IllegalStateException("ScreenManager.init(stage) must be called before showScreen.");
        }
        try {
            URL resource = ScreenManager.class.getResource(fxmlPath);
            if (resource == null) {
                throw new IllegalStateException("FXML screen not found: " + fxmlPath);
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();

            if (scene == null) {
                scene = new Scene(root, DEFAULT_WIDTH, DEFAULT_HEIGHT);
                installKeyboardNavigation(scene);
                stage.setScene(scene);
            } else {
                scene.setRoot(root);
            }

            currentScreen = fxmlPath;
            ThemeLoader.applyTheme(scene);

            if (!stage.isShowing()) {
                stage.show();
            }
            Platform.runLater(root::requestFocus);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load screen: " + fxmlPath, e);
        }
    }

    /**
     * Navigates back when Escape is pressed on secondary screens.
     */
    public void goBack() {
        if (REGISTER_FXML.equals(currentScreen)) {
            showLogin();
        } else if (DASHBOARD_FXML.equals(currentScreen)) {
            CurrentPlayer.clear();
            showLogin();
        }
    }

    private void installKeyboardNavigation(Scene targetScene) {
        targetScene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                goBack();
                event.consume();
            } else if (event.getCode() == KeyCode.ENTER) {
                Node focusOwner = targetScene.getFocusOwner();
                if (focusOwner instanceof Button button && !button.isDisabled()) {
                    button.fire();
                    event.consume();
                }
            }
        });
    }
}
