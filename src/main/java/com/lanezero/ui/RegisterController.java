package com.lanezero.ui;

import com.lanezero.db.AuthService;
import com.lanezero.db.DatabaseException;
import com.lanezero.db.DuplicateUsernameException;
import com.lanezero.db.InvalidInputException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;

/**
 * Controller for the desktop split-layout registration screen with password toggle and strength meter.
 */
public class RegisterController {

    private static final double STRENGTH_BAR_MAX_WIDTH = 160.0;

    @FXML
    private TextField usernameField;

    @FXML
    private TextField displayNameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private SVGPath passwordEyeIcon;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private TextField visibleConfirmPasswordField;

    @FXML
    private SVGPath confirmPasswordEyeIcon;

    @FXML
    private Region strengthFill;

    @FXML
    private Label strengthLabel;

    @FXML
    private SVGPath errorIcon;

    @FXML
    private Label errorLabel;

    private boolean passwordShown;
    private boolean confirmShown;

    @FXML
    public void initialize() {
        PasswordFieldSupport.bindTogglePair(passwordField, visiblePasswordField, passwordEyeIcon);
        PasswordFieldSupport.bindTogglePair(confirmPasswordField, visibleConfirmPasswordField, confirmPasswordEyeIcon);

        strengthFill.setMaxWidth(Region.USE_PREF_SIZE);
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> updateStrengthHint(newVal));
        updateStrengthHint("");
        clearError();
    }

    @FXML
    private void handleTogglePassword() {
        passwordShown = PasswordFieldSupport.toggle(passwordField, visiblePasswordField, passwordEyeIcon, passwordShown);
    }

    @FXML
    private void handleToggleConfirmPassword() {
        confirmShown = PasswordFieldSupport.toggle(
                confirmPasswordField, visibleConfirmPasswordField, confirmPasswordEyeIcon, confirmShown);
    }

    @FXML
    private void handleRegister() {
        clearError();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        if (password == null || !password.equals(confirmPassword)) {
            showError("Passwords do not match.");
            return;
        }

        try {
            AuthService authService = new AuthService();
            authService.register(usernameField.getText(), displayNameField.getText(), password);
            ScreenManager.getInstance().showLoginWithMessage("Account created! Sign in with your new credentials.");
        } catch (InvalidInputException | DuplicateUsernameException | DatabaseException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void handleBackToLogin() {
        ScreenManager.getInstance().showLogin();
    }

    private void updateStrengthHint(String password) {
        PasswordFieldSupport.Strength strength = PasswordFieldSupport.evaluateStrength(password);
        strengthFill.getStyleClass().removeAll("strength-weak", "strength-okay", "strength-strong");
        strengthLabel.getStyleClass().removeAll("error-label", "accent-label", "success-label", "dim-label");

        switch (strength) {
            case NONE -> {
                strengthFill.setPrefWidth(0);
                strengthLabel.getStyleClass().add("dim-label");
                strengthLabel.setText("At least 6 characters");
            }
            case WEAK -> {
                strengthFill.setPrefWidth(STRENGTH_BAR_MAX_WIDTH * 0.33);
                strengthFill.getStyleClass().add("strength-weak");
                strengthLabel.getStyleClass().add("error-label");
                strengthLabel.setText("Weak");
            }
            case OKAY -> {
                strengthFill.setPrefWidth(STRENGTH_BAR_MAX_WIDTH * 0.66);
                strengthFill.getStyleClass().add("strength-okay");
                strengthLabel.getStyleClass().add("accent-label");
                strengthLabel.setText("Okay");
            }
            case STRONG -> {
                strengthFill.setPrefWidth(STRENGTH_BAR_MAX_WIDTH);
                strengthFill.getStyleClass().add("strength-strong");
                strengthLabel.getStyleClass().add("success-label");
                strengthLabel.setText("Strong");
            }
        }
    }

    private void showError(String message) {
        errorIcon.setVisible(true);
        errorLabel.setText(message);
    }

    private void clearError() {
        errorIcon.setVisible(false);
        errorLabel.setText("");
    }
}
