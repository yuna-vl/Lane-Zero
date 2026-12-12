package com.lanezero.ui;

import com.lanezero.db.CurrentPlayer;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;

/**
 * Singleton that switches FXML screens in a 1280x720 desktop Stage over a shared
 * animated racing background, with fade transitions and keyboard navigation.
 */
public final class ScreenManager {

    public static final String LOGIN_FXML = "/fxml/login.fxml";
    public static final String REGISTER_FXML = "/fxml/register.fxml";
    public static final String DASHBOARD_FXML = "/fxml/dashboard.fxml";

    private static final double DEFAULT_WIDTH = 1280;
    private static final double DEFAULT_HEIGHT = 720;
    private static final double MIN_WIDTH = 1024;
    private static final double MIN_HEIGHT = 640;

    private static ScreenManager instance;

    private Stage stage;
    private Scene scene;
    private StackPane rootContainer;
    private StackPane screenHost;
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
     * Binds and configures the primary desktop Stage once at startup.
     */
    public void init(Stage primaryStage) {
        this.stage = primaryStage;
        this.stage.setTitle("Lane Zero");
        this.stage.setResizable(true);
        this.stage.setMinWidth(MIN_WIDTH);
        this.stage.setMinHeight(MIN_HEIGHT);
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
     * Consumes a one-time status message meant for the login screen after registration or logout.
     */
    public String consumePendingLoginMessage() {
        String message = pendingLoginMessage;
        pendingLoginMessage = null;
        return message;
    }

    /**
     * Loads the given FXML screen, swaps it into the shared host, and plays a fade-in animation.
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
            Parent screenRoot = loader.load();

            if (scene == null) {
                RacingBackground background = new RacingBackground();
                screenHost = new StackPane();
                rootContainer = new StackPane(background, screenHost);

                scene = new Scene(rootContainer, DEFAULT_WIDTH, DEFAULT_HEIGHT);
                installKeyboardNavigation(scene);
                stage.setScene(scene);
            }

            screenHost.getChildren().setAll(screenRoot);
            currentScreen = fxmlPath;
            ThemeLoader.applyTheme(scene);

            playFadeIn(screenRoot);

            if (!stage.isShowing()) {
                stage.show();
                stage.centerOnScreen();
            }
            Platform.runLater(screenRoot::requestFocus);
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
            showLoginWithMessage("You have been logged out.");
        }
    }

    /**
     * Smoothly fades in each screen when opened.
     */
    private void playFadeIn(Node screenRoot) {
        screenRoot.setOpacity(0.0);
        FadeTransition fade = new FadeTransition(Duration.millis(260), screenRoot);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.play();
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
