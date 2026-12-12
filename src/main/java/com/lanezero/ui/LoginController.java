package com.lanezero.ui;

import com.lanezero.db.AuthService;
import com.lanezero.db.DatabaseException;
import com.lanezero.db.InvalidInputException;
import com.lanezero.db.InvalidLoginException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.shape.SVGPath;

/**
 * Controller for the desktop split-layout sign-in screen.
 */
public class LoginController {

    private static final String ERROR_ICON_PATH =
            "M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z";
    private static final String SUCCESS_ICON_PATH =
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z";

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private SVGPath passwordEyeIcon;

    @FXML
    private SVGPath messageIcon;

    @FXML
    private Label messageLabel;

    private boolean passwordShown;

    @FXML
    public void initialize() {
        PasswordFieldSupport.bindTogglePair(passwordField, visiblePasswordField, passwordEyeIcon);

        String pending = ScreenManager.getInstance().consumePendingLoginMessage();
        if (pending != null && !pending.isBlank()) {
            showSuccess(pending);
        } else {
            clearMessage();
        }
    }

    @FXML
    private void handleTogglePassword() {
        passwordShown = PasswordFieldSupport.toggle(passwordField, visiblePasswordField, passwordEyeIcon, passwordShown);
    }

    @FXML
    private void handleLogin() {
        clearMessage();
        try {
            AuthService authService = new AuthService();
            authService.login(usernameField.getText(), passwordField.getText());
            ScreenManager.getInstance().showDashboard();
        } catch (InvalidInputException | InvalidLoginException | DatabaseException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void handleGoToRegister() {
        ScreenManager.getInstance().showRegister();
    }

    private void showError(String text) {
        messageIcon.setContent(ERROR_ICON_PATH);
        messageIcon.getStyleClass().setAll("danger-icon");
        messageIcon.setVisible(true);
        messageLabel.getStyleClass().setAll("error-label");
        messageLabel.setText(text);
    }

    private void showSuccess(String text) {
        messageIcon.setContent(SUCCESS_ICON_PATH);
        messageIcon.getStyleClass().setAll("accent-icon");
        messageIcon.setVisible(true);
        messageLabel.getStyleClass().setAll("success-label");
        messageLabel.setText(text);
    }

    private void clearMessage() {
        messageIcon.setVisible(false);
        messageLabel.setText("");
    }
}
