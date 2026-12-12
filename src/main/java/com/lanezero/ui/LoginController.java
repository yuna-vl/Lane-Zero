package com.lanezero.ui;

import com.lanezero.db.AuthService;
import com.lanezero.db.DatabaseException;
import com.lanezero.db.InvalidInputException;
import com.lanezero.db.InvalidLoginException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for the player sign-in screen.
 */
public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label messageLabel;

    @FXML
    public void initialize() {
        String pending = ScreenManager.getInstance().consumePendingLoginMessage();
        if (pending != null && !pending.isBlank()) {
            showSuccess(pending);
        } else {
            clearMessage();
        }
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
        messageLabel.getStyleClass().removeAll("success-label", "error-label");
        messageLabel.getStyleClass().add("error-label");
        messageLabel.setText(text);
    }

    private void showSuccess(String text) {
        messageLabel.getStyleClass().removeAll("error-label", "success-label");
        messageLabel.getStyleClass().add("success-label");
        messageLabel.setText(text);
    }

    private void clearMessage() {
        messageLabel.setText("");
    }
}
