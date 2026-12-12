package com.lanezero.ui;

import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.shape.SVGPath;

/**
 * Shared helper for password show/hide toggles and password-strength evaluation.
 */
final class PasswordFieldSupport {

    static final String EYE_OPEN_PATH =
            "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5z"
            + "M12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z"
            + "m0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z";

    static final String EYE_OFF_PATH =
            "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.43-4.75"
            + "-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7z"
            + "M2 4.27l2.28 2.28.46.46C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84"
            + "l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zM7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3"
            + ".22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2z";

    enum Strength {
        NONE, WEAK, OKAY, STRONG
    }

    private PasswordFieldSupport() {
    }

    /**
     * Binds a PasswordField and plain TextField to the same text so toggling stays in sync.
     */
    static void bindTogglePair(PasswordField hiddenField, TextField visibleField, SVGPath eyeIcon) {
        visibleField.textProperty().bindBidirectional(hiddenField.textProperty());
        setShown(hiddenField, visibleField, eyeIcon, false);
    }

    /**
     * Toggles visibility between the masked PasswordField and unmasked TextField.
     */
    static boolean toggle(PasswordField hiddenField, TextField visibleField, SVGPath eyeIcon, boolean currentlyShown) {
        boolean nextShown = !currentlyShown;
        setShown(hiddenField, visibleField, eyeIcon, nextShown);
        if (nextShown) {
            visibleField.requestFocus();
            visibleField.positionCaret(visibleField.getText().length());
        } else {
            hiddenField.requestFocus();
            hiddenField.positionCaret(hiddenField.getText().length());
        }
        return nextShown;
    }

    private static void setShown(PasswordField hiddenField, TextField visibleField, SVGPath eyeIcon, boolean shown) {
        hiddenField.setVisible(!shown);
        hiddenField.setManaged(!shown);
        visibleField.setVisible(shown);
        visibleField.setManaged(shown);
        eyeIcon.setContent(shown ? EYE_OFF_PATH : EYE_OPEN_PATH);
    }

    /**
     * Scores a password into NONE, WEAK, OKAY, or STRONG for the registration strength bar.
     */
    static Strength evaluateStrength(String password) {
        if (password == null || password.isEmpty()) {
            return Strength.NONE;
        }
        if (password.length() < 6) {
            return Strength.WEAK;
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSymbol = false;

        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else {
                hasSymbol = true;
            }
        }

        int categories = (hasUpper ? 1 : 0) + (hasLower ? 1 : 0) + (hasDigit ? 1 : 0) + (hasSymbol ? 1 : 0);
        if (password.length() >= 10 && categories >= 3) {
            return Strength.STRONG;
        }
        if (password.length() >= 8 && categories >= 2) {
            return Strength.OKAY;
        }
        if (categories >= 2) {
            return Strength.OKAY;
        }
        return Strength.WEAK;
    }
}
