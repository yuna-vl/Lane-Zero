package com.lanezero.car.service;

import static org.junit.jupiter.api.Assertions.*;

import com.lanezero.car.Car;
import com.lanezero.car.CarType;
import com.lanezero.car.MuscleCar;
import com.lanezero.car.SportsCar;
import com.lanezero.car.UpgradeType;
import com.lanezero.car.dao.CarDAO;
import com.lanezero.car.dao.CarRecord;
import com.lanezero.car.dao.OwnedCar;
import com.lanezero.car.dao.TestDb;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GarageServiceTest {

    private TestDb db;
    private CarDAO dao;
    private GarageService garage;
    private int player;
    private int sportsId;
    private int muscleId;
    private int superId;

    @BeforeEach
    void setUp() throws SQLException {
        db = new TestDb();
        dao = new CarDAO(db.provider());
        garage = new GarageService(dao, db.gateway());
        player = db.addPlayer("ana", 10_000);
        List<CarRecord> cars = dao.findAllCars();
        sportsId = cars.get(0).carId();
        muscleId = cars.get(1).carId();
        superId = cars.get(2).carId();
    }

    @Test
    void starterCarIsGrantedOnceAndSelected() throws SQLException {
        assertTrue(garage.ensureStarterCar(player).success());
        assertTrue(garage.ensureStarterCar(player).success());
        List<OwnedCar> owned = garage.getGarage(player);
        assertEquals(1, owned.size());
        assertEquals(CarType.SPORTS, owned.get(0).car().type());
        assertTrue(owned.get(0).selected());
        assertEquals(10_000, db.credits(player), "starter car is free");
    }

    @Test
    void purchaseDeductsCreditsAndAddsCar() throws SQLException {
        garage.ensureStarterCar(player);
        GarageResult r = garage.purchaseCar(player, muscleId);
        assertTrue(r.success(), r.message());
        assertEquals(2000, db.credits(player));
        assertEquals(2, garage.getGarage(player).size());
    }

    @Test
    void cannotBuyWhatYouCannotAfford() throws SQLException {
        garage.ensureStarterCar(player);
        GarageResult r = garage.purchaseCar(player, superId);
        assertFalse(r.success());
        assertTrue(r.message().contains("Not enough credits"));
        assertEquals(10_000, db.credits(player));
        assertEquals(1, db.count("Player_Car"));
    }

    @Test
    void cannotBuyTheSameCarTwiceOrAnUnknownCar() throws SQLException {
        garage.purchaseCar(player, muscleId);
        int after = db.credits(player);
        assertFalse(garage.purchaseCar(player, muscleId).success());
        assertFalse(garage.purchaseCar(player, 12345).success());
        assertEquals(after, db.credits(player));
    }

    @Test
    void failedPurchaseRollsBackTheCreditDeduction() throws SQLException {
        // sabotage the Upgrade table AFTER the credits would be deducted but before the purchase completes
        try (Statement st = db.connection.createStatement()) {
            st.execute("DROP TABLE Upgrade");
        }
        GarageResult r = garage.purchaseCar(player, muscleId);
        assertFalse(r.success());
        assertTrue(r.message().startsWith("Database problem"));
        assertEquals(10_000, db.credits(player), "credits restored by the rollback");
        assertEquals(0, db.count("Player_Car"), "no half-bought car");
    }

    @Test
    void upgradeCostsCreditsAndRaisesLevelUntilMax() throws SQLException {
        garage.ensureStarterCar(player);
        int pc = garage.getGarage(player).get(0).playerCarId();
        int expected = 10_000;
        for (int level = 0; level < UpgradeType.MAX_LEVEL; level++) {
            expected -= UpgradeType.TYRES.costForNextLevel(level);
            GarageResult r = garage.upgrade(player, pc, UpgradeType.TYRES);
            assertTrue(r.success(), r.message());
            assertEquals(expected, db.credits(player));
        }
        assertEquals(5, garage.getGarage(player).get(0).upgradeLevel(UpgradeType.TYRES));
        GarageResult max = garage.upgrade(player, pc, UpgradeType.TYRES);
        assertFalse(max.success());
        assertTrue(max.message().contains("maximum"));
        assertEquals(expected, db.credits(player));
    }

    @Test
    void upgradeWithoutCreditsChangesNothing() throws SQLException {
        int poor = db.addPlayer("poor", 100);
        garage.ensureStarterCar(poor);
        int pc = garage.getGarage(poor).get(0).playerCarId();
        assertFalse(garage.upgrade(poor, pc, UpgradeType.ENGINE).success());
        assertEquals(100, db.credits(poor));
        assertEquals(0, garage.getGarage(poor).get(0).upgradeLevel(UpgradeType.ENGINE));
    }

    @Test
    void failedUpgradeRollsBackCredits() throws SQLException {
        garage.ensureStarterCar(player);
        int pc = garage.getGarage(player).get(0).playerCarId();
        try (Statement st = db.connection.createStatement()) {
            st.execute("CREATE TRIGGER block_upgrade BEFORE UPDATE ON Upgrade "
                    + "BEGIN SELECT RAISE(ABORT, 'disk full'); END");
        }
        GarageResult r = garage.upgrade(player, pc, UpgradeType.ENGINE);
        assertFalse(r.success());
        assertEquals(10_000, db.credits(player));
    }

    @Test
    void cannotUpgradeAnotherPlayersCar() throws SQLException {
        int other = db.addPlayer("bo", 5000);
        garage.ensureStarterCar(other);
        int theirs = garage.getGarage(other).get(0).playerCarId();
        GarageResult r = garage.upgrade(player, theirs, UpgradeType.ENGINE);
        assertFalse(r.success());
        assertEquals(10_000, db.credits(player));
        assertEquals(5000, db.credits(other));
    }

    @Test
    void selectingChangesTheCarThatIsBuilt() throws SQLException {
        garage.ensureStarterCar(player);
        garage.purchaseCar(player, muscleId);
        assertInstanceOf(SportsCar.class, garage.createSelectedCar(player).orElseThrow());
        int muscle = garage.getGarage(player).get(1).playerCarId();
        assertTrue(garage.selectCar(player, muscle).success());
        assertInstanceOf(MuscleCar.class, garage.createSelectedCar(player).orElseThrow());
        assertFalse(garage.selectCar(player, 999).success());
    }

    @Test
    void builtCarCarriesItsPurchasedUpgrades() throws SQLException {
        garage.ensureStarterCar(player);
        int pc = garage.getGarage(player).get(0).playerCarId();
        garage.upgrade(player, pc, UpgradeType.ENGINE);
        garage.upgrade(player, pc, UpgradeType.ENGINE);
        Car built = garage.createSelectedCar(player).orElseThrow();
        assertEquals(2, built.getUpgradeLevel(UpgradeType.ENGINE));
        assertTrue(built.getMaxSpeed() > new SportsCar().getMaxSpeed());
    }

    @Test
    void noCarMeansNoSelectedCar() throws SQLException {
        assertTrue(garage.createSelectedCar(player).isEmpty());
    }

    // ------------------------------------------------------------------ validation

    @Test
    void invalidArgumentsAreRejectedWithMessagesNotExceptions() {
        assertFalse(garage.purchaseCar(0, muscleId).success());
        assertFalse(garage.purchaseCar(-5, muscleId).success());
        assertFalse(garage.purchaseCar(player, 0).success());
        assertFalse(garage.selectCar(0, 1).success());
        assertFalse(garage.ensureStarterCar(0).success());
        assertFalse(garage.upgrade(0, 1, UpgradeType.ENGINE).success());
        assertFalse(garage.upgrade(player, 1, null).success());
    }

    @Test
    void constructorRejectsMissingCollaborators() {
        assertThrows(NullPointerException.class, () -> new GarageService(null, db.gateway()));
        assertThrows(NullPointerException.class, () -> new GarageService(dao, null));
        assertThrows(NullPointerException.class, () -> new CarDAO(null));
    }

    @Test
    void databaseErrorsComeBackAsFriendlyResultsNotExceptions() throws SQLException {
        db.connection.close();
        GarageResult r = garage.purchaseCar(player, muscleId);
        assertFalse(r.success());
        assertTrue(r.message().startsWith("Database problem"));
        assertFalse(garage.selectCar(player, 1).success());
        assertFalse(garage.upgrade(player, 1, UpgradeType.ENGINE).success());
        assertFalse(garage.ensureStarterCar(player).success());
    }
}
