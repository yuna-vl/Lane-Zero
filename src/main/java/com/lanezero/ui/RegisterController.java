package com.lanezero.ui;

import com.lanezero.db.AuthService;
import com.lanezero.db.DatabaseException;
import com.lanezero.db.DuplicateUsernameException;
import com.lanezero.db.InvalidInputException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for the new player registration screen.
 */
public class RegisterController {

    @FXML
    private TextField usernameField;

    @FXML
    private TextField displayNameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    @FXML
    public void initialize() {
        errorLabel.setText("");
    }

    @FXML
    private void handleRegister() {
        errorLabel.setText("");
        try {
            AuthService authService = new AuthService();
            authService.register(
                    usernameField.getText(),
                    displayNameField.getText(),
                    passwordField.getText()
            );
            ScreenManager.getInstance().showLoginWithMessage("Account created! Sign in with your new credentials.");
        } catch (InvalidInputException | DuplicateUsernameException | DatabaseException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleBackToLogin() {
        ScreenManager.getInstance().showLogin();
    }
}
