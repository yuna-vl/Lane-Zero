package com.lanezero.car.ui;

import com.lanezero.car.dao.CarRecord;
import com.lanezero.car.dao.OwnedCar;
import com.lanezero.car.Car;
import com.lanezero.car.CarFactory;
import com.lanezero.car.CarType;
import com.lanezero.car.UpgradeType;
import com.lanezero.car.service.GarageResult;
import com.lanezero.car.service.GarageService;
import com.lanezero.car.view.CarModelFactory;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.fxml.FXML;
import javafx.geometry.Point3D;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * PERSON 2. Controller of /fxml/Garage.fxml: browse the three cars on a 3D turntable, buy, select and upgrade.
 * Wiring (after FXMLLoader.load, because the controller needs the logged-in player):
 * {@code controller.configure(garageService, player.getId(), navigation)}.
 * Call {@link #dispose()} if the screen is discarded (the turntable also stops by itself when the
 * screen leaves the scene).
 */
public class GarageController {

    // reference maxima so stat bars are comparable between cars (fully upgraded cars stay below 1.0)
    private static final double SPEED_REF = 100, ACCEL_REF = 40, BRAKE_REF = 65, STEER_REF = 3.2, GRIP_REF = 10;

    private record Entry(CarRecord car, OwnedCar owned) {
        boolean isOwned() {
            return owned != null;
        }
    }

    @FXML private Label creditsLabel;
    @FXML private Label carNameLabel;
    @FXML private Label carClassLabel;
    @FXML private Label ownershipLabel;
    @FXML private Label messageLabel;
    @FXML private ListView<Entry> carList;
    @FXML private StackPane previewPane;
    @FXML private ProgressBar speedBar;
    @FXML private ProgressBar accelBar;
    @FXML private ProgressBar brakeBar;
    @FXML private ProgressBar handlingBar;
    @FXML private ProgressBar gripBar;
    @FXML private ProgressBar engineBar;
    @FXML private ProgressBar brakesBar;
    @FXML private ProgressBar tyresBar;
    @FXML private ProgressBar nitroBar;
    @FXML private Button engineButton;
    @FXML private Button brakesButton;
    @FXML private Button tyresButton;
    @FXML private Button nitroButton;
    @FXML private Button buyButton;
    @FXML private Button selectButton;

    private final Map<UpgradeType, ProgressBar> upgradeBars = new EnumMap<>(UpgradeType.class);
    private final Map<UpgradeType, Button> upgradeButtons = new EnumMap<>(UpgradeType.class);

    private GarageService service;
    private int playerId;
    private NavigationHooks navigation;

    private Group turntable;
    private RotateTransition spin;
    private CarType shownModel;

    @FXML
    void initialize() {
        upgradeBars.put(UpgradeType.ENGINE, engineBar);
        upgradeBars.put(UpgradeType.BRAKES, brakesBar);
        upgradeBars.put(UpgradeType.TYRES, tyresBar);
        upgradeBars.put(UpgradeType.NITRO, nitroBar);
        upgradeButtons.put(UpgradeType.ENGINE, engineButton);
        upgradeButtons.put(UpgradeType.BRAKES, brakesButton);
        upgradeButtons.put(UpgradeType.TYRES, tyresButton);
        upgradeButtons.put(UpgradeType.NITRO, nitroButton);

        carList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Entry item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String state = item.isOwned() ? (item.owned().selected() ? "SELECTED" : "OWNED")
                            : (item.car().price() == 0 ? "FREE" : item.car().price() + " cr");
                    setText(item.car().name() + "  -  " + item.car().type().getDisplayName() + "  [" + state + "]");
                }
            }
        });
        carList.getSelectionModel().selectedItemProperty().addListener((obs, old, entry) -> showDetails(entry));
        buildPreview();
        showDetails(null);
    }

    public void configure(GarageService service, int playerId, NavigationHooks navigation) {
        this.service = Objects.requireNonNull(service, "service");
        this.navigation = Objects.requireNonNull(navigation, "navigation");
        this.playerId = playerId;
        refresh(null);
    }

    public void dispose() {
        if (spin != null) {
            spin.stop();
        }
    }

    // ------------------------------------------------------------------ actions

    @FXML
    void onBuy() {
        Entry e = current();
        if (e != null && !e.isOwned()) {
            apply(service.purchaseCar(playerId, e.car().carId()), e.car().carId());
        }
    }

    @FXML
    void onSelect() {
        Entry e = current();
        if (e != null && e.isOwned()) {
            apply(service.selectCar(playerId, e.owned().playerCarId()), e.car().carId());
        }
    }

    @FXML void onUpgradeEngine() { upgrade(UpgradeType.ENGINE); }
    @FXML void onUpgradeBrakes() { upgrade(UpgradeType.BRAKES); }
    @FXML void onUpgradeTyres() { upgrade(UpgradeType.TYRES); }
    @FXML void onUpgradeNitro() { upgrade(UpgradeType.NITRO); }

    @FXML
    void onBack() {
        if (navigation != null) {
            navigation.navigateTo(ScreenIds.MAIN_MENU);
        }
    }

    private void upgrade(UpgradeType type) {
        Entry e = current();
        if (e != null && e.isOwned()) {
            apply(service.upgrade(playerId, e.owned().playerCarId(), type), e.car().carId());
        }
    }

    private void apply(GarageResult result, int keepCarId) {
        refresh(keepCarId);
        showMessage(result.message(), !result.success());
    }

    // ------------------------------------------------------------------ view updates

    private void refresh(Integer keepCarId) {
        if (service == null) {
            return;
        }
        try {
            int wanted = keepCarId != null ? keepCarId
                    : (current() != null ? current().car().carId() : -1);
            Map<Integer, OwnedCar> owned = new java.util.HashMap<>();
            for (OwnedCar oc : service.getGarage(playerId)) {
                owned.put(oc.car().carId(), oc);
            }
            List<Entry> entries = new java.util.ArrayList<>();
            for (CarRecord rec : service.getCatalogue()) {
                entries.add(new Entry(rec, owned.get(rec.carId())));
            }
            Entry toSelect = entries.stream().filter(e -> e.car().carId() == wanted).findFirst()
                    .or(() -> entries.stream().filter(e -> e.isOwned() && e.owned().selected()).findFirst())
                    .orElse(entries.isEmpty() ? null : entries.get(0));
            carList.getItems().setAll(entries);
            carList.getSelectionModel().select(toSelect);
            carList.refresh();
            creditsLabel.setText("Credits: " + service.getCredits(playerId));
            showDetails(toSelect);
        } catch (SQLException e) {
            showMessage("Could not load the garage: " + e.getMessage(), true);
        }
    }

    private Entry current() {
        return carList == null ? null : carList.getSelectionModel().getSelectedItem();
    }

    private void showDetails(Entry entry) {
        boolean has = entry != null;
        boolean owned = has && entry.isOwned();
        carNameLabel.setText(has ? entry.car().name() : "No car selected");
        carClassLabel.setText(has ? entry.car().type().getDisplayName() : "");
        ownershipLabel.setText(!has ? "" : owned
                ? (entry.owned().selected() ? "In use" : "In your garage")
                : (entry.car().price() == 0 ? "Free" : "Price: " + entry.car().price() + " credits"));

        buyButton.setVisible(has && !owned);
        buyButton.setManaged(has && !owned);
        buyButton.setText(has && entry.car().price() > 0 ? "Buy (" + entry.car().price() + ")" : "Get for free");
        selectButton.setVisible(owned);
        selectButton.setManaged(owned);
        selectButton.setDisable(owned && entry.owned().selected());
        selectButton.setText(owned && entry.owned().selected() ? "Selected" : "Select this car");

        if (!has) {
            for (ProgressBar b : List.of(speedBar, accelBar, brakeBar, handlingBar, gripBar)) {
                b.setProgress(0);
            }
        } else {
            Car preview = owned ? GarageService.buildCar(entry.owned())
                    : CarFactory.create(entry.car().type(), entry.car().name(), entry.car().stats());
            speedBar.setProgress(clamp(preview.getMaxSpeed() / SPEED_REF));
            accelBar.setProgress(clamp(preview.getAcceleration() / ACCEL_REF));
            brakeBar.setProgress(clamp(preview.getBrakeForce() / BRAKE_REF));
            handlingBar.setProgress(clamp(preview.getSteeringRate() / STEER_REF));
            gripBar.setProgress(clamp(preview.getGrip() / GRIP_REF));
            showModel(entry.car().type());
        }

        for (UpgradeType type : UpgradeType.values()) {
            int level = owned ? entry.owned().upgradeLevel(type) : 0;
            upgradeBars.get(type).setProgress((double) level / UpgradeType.MAX_LEVEL);
            Button btn = upgradeButtons.get(type);
            btn.setDisable(!owned || level >= UpgradeType.MAX_LEVEL);
            btn.setText(!owned ? type.getDisplayName() + " (locked)"
                    : level >= UpgradeType.MAX_LEVEL ? type.getDisplayName() + " MAX"
                    : type.getDisplayName() + " Lv" + level + " -> " + (level + 1)
                    + " (" + type.costForNextLevel(level) + ")");
        }
    }

    private void showMessage(String text, boolean error) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("lz-error", "lz-success");
        messageLabel.getStyleClass().add(error ? "lz-error" : "lz-success");
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    // ------------------------------------------------------------------ 3D turntable

    private void buildPreview() {
        turntable = new Group();
        Group world = new Group(turntable);
        world.getChildren().addAll(new AmbientLight(Color.gray(0.45)), light());

        PerspectiveCamera camera = new PerspectiveCamera(true);
        camera.setNearClip(0.1);
        camera.setFarClip(100);
        camera.setTranslateY(-2.6);
        camera.setTranslateZ(-9.5);
        camera.getTransforms().add(new Rotate(-14, Rotate.X_AXIS));

        SubScene sub = new SubScene(world, 400, 300, true, SceneAntialiasing.BALANCED);
        sub.setCamera(camera);
        sub.setFill(Color.TRANSPARENT);
        sub.widthProperty().bind(previewPane.widthProperty());
        sub.heightProperty().bind(previewPane.heightProperty());
        previewPane.getChildren().add(sub);

        spin = new RotateTransition(Duration.seconds(14), turntable);
        spin.setAxis(new Point3D(0, 1, 0));
        spin.setByAngle(360);
        spin.setInterpolator(Interpolator.LINEAR);
        spin.setCycleCount(Animation.INDEFINITE);
        previewPane.sceneProperty().addListener((obs, old, scene) -> {
            if (scene == null) {
                spin.pause();
            } else {
                spin.play();
            }
        });
    }

    private static PointLight light() {
        PointLight light = new PointLight(Color.WHITE);
        light.setTranslateX(-7);
        light.setTranslateY(-9);
        light.setTranslateZ(-8);
        return light;
    }

    private void showModel(CarType type) {
        if (type != shownModel) {
            shownModel = type;
            turntable.getChildren().setAll(CarModelFactory.createModel(type));
        }
    }
}
