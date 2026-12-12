package com.lanezero.car.ui;

import com.lanezero.car.service.GameSettings;
import com.lanezero.car.service.GameSettings.GraphicsQuality;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * PERSON 2. Controller of /fxml/Settings.fxml. Edits a {@link GameSettings}; nothing is stored until
 * the player presses Save. Wiring: {@code controller.configure(settings, navigation)}.
 * Optionally {@link #setOnSettingsSaved} lets other members react at once (e.g. toggle fullscreen).
 */
public class SettingsController {

    @FXML private Slider masterSlider;
    @FXML private Slider sfxSlider;
    @FXML private Slider musicSlider;
    @FXML private Label masterValue;
    @FXML private Label sfxValue;
    @FXML private Label musicValue;
    @FXML private ComboBox<GraphicsQuality> qualityBox;
    @FXML private CheckBox fpsCheck;
    @FXML private CheckBox fullscreenCheck;
    @FXML private Label statusLabel;

    private GameSettings settings;
    private NavigationHooks navigation;
    private Consumer<GameSettings> onSettingsSaved = s -> { };

    @FXML
    void initialize() {
        qualityBox.getItems().setAll(GraphicsQuality.values());
        bindPercent(masterSlider, masterValue);
        bindPercent(sfxSlider, sfxValue);
        bindPercent(musicSlider, musicValue);
    }

    public void configure(GameSettings settings, NavigationHooks navigation) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.navigation = Objects.requireNonNull(navigation, "navigation");
        showSettings();
    }

    public void setOnSettingsSaved(Consumer<GameSettings> callback) {
        this.onSettingsSaved = callback == null ? s -> { } : callback;
    }

    private void showSettings() {
        masterSlider.setValue(settings.getMasterVolume());
        sfxSlider.setValue(settings.getSfxVolume());
        musicSlider.setValue(settings.getMusicVolume());
        qualityBox.setValue(settings.getGraphicsQuality());
        fpsCheck.setSelected(settings.isShowFps());
        fullscreenCheck.setSelected(settings.isFullscreen());
        statusLabel.setText("");
    }

    @FXML
    void onSave() {
        if (settings == null) {
            return;
        }
        settings.setMasterVolume(masterSlider.getValue());
        settings.setSfxVolume(sfxSlider.getValue());
        settings.setMusicVolume(musicSlider.getValue());
        settings.setGraphicsQuality(qualityBox.getValue());
        settings.setShowFps(fpsCheck.isSelected());
        settings.setFullscreen(fullscreenCheck.isSelected());
        try {
            settings.save();
            statusLabel.setText("Settings saved.");
        } catch (RuntimeException e) {
            statusLabel.setText("Could not save settings: " + e.getMessage());
            return;
        }
        onSettingsSaved.accept(settings);
    }

    @FXML
    void onReset() {
        if (settings == null) {
            return;
        }
        settings.resetToDefaults();
        showSettings();
        statusLabel.setText("Defaults restored - press Save to keep them.");
    }

    @FXML
    void onBack() {
        if (navigation != null) {
            navigation.navigateTo(ScreenIds.MAIN_MENU);
        }
    }

    private static void bindPercent(Slider slider, Label label) {
        slider.valueProperty().addListener((obs, old, v) ->
                label.setText(Math.round(v.doubleValue() * 100) + "%"));
        label.setText(Math.round(slider.getValue() * 100) + "%");
    }
}
