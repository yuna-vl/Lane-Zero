package com.lanezero.car.service;

import com.lanezero.car.dao.CarDAO;
import com.lanezero.car.dao.CarRecord;
import com.lanezero.car.dao.OwnedCar;
import com.lanezero.car.Car;
import com.lanezero.car.CarFactory;
import com.lanezero.car.UpgradeType;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * PERSON 2. Garage business rules: buying cars, selecting the active car, buying upgrades and
 * building the {@link Car} that Person 1/3 put on the grid.
 *
 * <p>The player is identified only by the {@code playerId} that Person 4's AuthService produced; the
 * balance comes from the {@link CreditsGateway} hook. Mutating methods never throw for rule violations
 * or database errors: they return a {@link GarageResult} with a message for the UI.</p>
 */
public class GarageService {

    private static final GarageResult INVALID_PLAYER = GarageResult.fail("You must be logged in to use the garage.");

    private final CarDAO carDao;
    private final CreditsGateway credits;

    public GarageService(CarDAO carDao, CreditsGateway credits) {
        this.carDao = Objects.requireNonNull(carDao, "carDao");
        this.credits = Objects.requireNonNull(credits, "credits");
    }

    // ------------------------------------------------------------------ queries

    public List<CarRecord> getCatalogue() throws SQLException {
        return carDao.findAllCars();
    }

    public List<OwnedCar> getGarage(int playerId) throws SQLException {
        return carDao.findOwnedCars(playerId);
    }

    public int getCredits(int playerId) throws SQLException {
        return credits.getCredits(playerId);
    }

    public Optional<OwnedCar> getSelectedCar(int playerId) throws SQLException {
        return carDao.findSelectedCar(playerId);
    }

    /**
     * Builds the player's currently selected car with every upgrade applied, ready to be placed on the
     * grid ({@link Car#placeAt}). Empty if the player owns no car (call {@link #ensureStarterCar} first).
     */
    public Optional<Car> createSelectedCar(int playerId) throws SQLException {
        return getSelectedCar(playerId).map(GarageService::buildCar);
    }

    public static Car buildCar(OwnedCar owned) {
        CarRecord rec = owned.car();
        return CarFactory.create(rec.type(), rec.name(), rec.stats(), owned.upgrades());
    }

    // ------------------------------------------------------------------ actions

    /**
     * Gives a new player the free starter car (the cheapest catalogue car with price 0). Idempotent:
     * does nothing if the player already owns a car. Person 4 should call this after registration or
     * on first dashboard load.
     */
    public GarageResult ensureStarterCar(int playerId) {
        if (playerId <= 0) {
            return INVALID_PLAYER;
        }
        try {
            if (!carDao.findOwnedCars(playerId).isEmpty()) {
                return GarageResult.ok("Garage already has cars.");
            }
            Optional<CarRecord> starter = carDao.findAllCars().stream().filter(c -> c.price() == 0).findFirst();
            if (starter.isEmpty()) {
                return GarageResult.fail("No free starter car in the catalogue.");
            }
            carDao.addPlayerCar(playerId, starter.get().carId());
            return GarageResult.ok("Welcome! " + starter.get().name() + " added to your garage.");
        } catch (SQLException e) {
            return dbError(e);
        }
    }

    /** Buys a car: credits deduction + Player_Car/Upgrade rows happen in ONE transaction. */
    public GarageResult purchaseCar(int playerId, int carId) {
        if (playerId <= 0) {
            return INVALID_PLAYER;
        }
        if (carId <= 0) {
            return GarageResult.fail("That car does not exist.");
        }
        try {
            return carDao.executeInTransaction(c -> {
                Optional<CarRecord> car = carDao.findCarById(c, carId);
                if (car.isEmpty()) {
                    return GarageResult.fail("That car does not exist.");
                }
                if (carDao.ownsCar(c, playerId, carId)) {
                    return GarageResult.fail("You already own the " + car.get().name() + ".");
                }
                int price = car.get().price();
                if (price > 0 && !credits.tryDeduct(c, playerId, price)) {
                    return GarageResult.fail("Not enough credits: the " + car.get().name()
                            + " costs " + price + ".");
                }
                carDao.addPlayerCar(c, playerId, carId);
                return GarageResult.ok("Purchased the " + car.get().name() + "!");
            });
        } catch (SQLException | RuntimeException e) {
            return dbError(e);
        }
    }

    public GarageResult selectCar(int playerId, int playerCarId) {
        if (playerId <= 0) {
            return INVALID_PLAYER;
        }
        try {
            return carDao.selectCar(playerId, playerCarId)
                    ? GarageResult.ok("Car selected.")
                    : GarageResult.fail("That car is not in your garage.");
        } catch (SQLException e) {
            return dbError(e);
        }
    }

    /** Buys the next level of {@code type}: credits deduction + Upgrade row in ONE transaction. */
    public GarageResult upgrade(int playerId, int playerCarId, UpgradeType type) {
        if (playerId <= 0) {
            return INVALID_PLAYER;
        }
        if (type == null) {
            return GarageResult.fail("Choose an upgrade first.");
        }
        try {
            return carDao.executeInTransaction(c -> {
                Optional<OwnedCar> found = carDao.findOwnedCar(c, playerCarId);
                if (found.isEmpty() || found.get().playerId() != playerId) {
                    return GarageResult.fail("That car is not in your garage.");
                }
                int level = found.get().upgradeLevel(type);
                if (level >= UpgradeType.MAX_LEVEL) {
                    return GarageResult.fail(type.getDisplayName() + " is already at maximum level.");
                }
                int cost = type.costForNextLevel(level);
                if (!credits.tryDeduct(c, playerId, cost)) {
                    return GarageResult.fail("Not enough credits: this upgrade costs " + cost + ".");
                }
                carDao.setUpgradeLevel(c, playerCarId, type, level + 1);
                return GarageResult.ok(type.getDisplayName() + " upgraded to level " + (level + 1) + ".");
            });
        } catch (SQLException | RuntimeException e) {
            return dbError(e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static GarageResult dbError(Exception e) {
        return GarageResult.fail("Database problem, nothing was changed: " + e.getMessage());
    }
}
