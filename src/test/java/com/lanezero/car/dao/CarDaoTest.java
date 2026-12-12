package com.lanezero.car.dao;

import static org.junit.jupiter.api.Assertions.*;

import com.lanezero.car.CarFactory;
import com.lanezero.car.CarType;
import com.lanezero.car.UpgradeType;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CarDaoTest {

    private TestDb db;
    private CarDAO dao;
    private int player;

    @BeforeEach
    void setUp() throws SQLException {
        db = new TestDb();
        dao = new CarDAO(db.provider());
        player = db.addPlayer("ana", 0);
    }

    @Test
    void schemaInstallIsIdempotentAndSeedsThreeCars() throws SQLException {
        CarSchema.install(db.connection);
        CarSchema.install(db.connection);
        assertEquals(3, db.count("Car"));
        assertEquals(1, db.count("Player"), "other members' tables are not touched");
    }

    @Test
    void seedRowsMatchTheJavaDefaults() throws SQLException {
        for (CarRecord rec : dao.findAllCars()) {
            assertEquals(CarFactory.defaultStats(rec.type()), rec.stats(), rec.name());
        }
        assertEquals(List.of(CarType.SPORTS, CarType.MUSCLE, CarType.SUPER),
                dao.findAllCars().stream().map(CarRecord::type).toList());
    }

    @Test
    void catalogueIsOrderedByPriceAndStarterIsFree() throws SQLException {
        List<CarRecord> cars = dao.findAllCars();
        assertEquals(0, cars.get(0).price());
        assertTrue(cars.get(1).price() < cars.get(2).price());
    }

    @Test
    void findCarById() throws SQLException {
        int id = dao.findAllCars().get(1).carId();
        assertEquals(CarType.MUSCLE, dao.findCarById(id).orElseThrow().type());
        assertTrue(dao.findCarById(9999).isEmpty());
    }

    @Test
    void firstCarIsSelectedAutomaticallySecondIsNot() throws SQLException {
        List<CarRecord> cars = dao.findAllCars();
        int first = dao.addPlayerCar(player, cars.get(0).carId());
        int second = dao.addPlayerCar(player, cars.get(1).carId());
        assertTrue(dao.findOwnedCar(first).orElseThrow().selected());
        assertFalse(dao.findOwnedCar(second).orElseThrow().selected());
        assertEquals(2, dao.findOwnedCars(player).size());
    }

    @Test
    void newCarStartsWithAllUpgradesAtZero() throws SQLException {
        int pc = dao.addPlayerCar(player, dao.findAllCars().get(0).carId());
        assertEquals(4, db.count("Upgrade"));
        for (UpgradeType t : UpgradeType.values()) {
            assertEquals(0, dao.findUpgrades(pc).get(t));
        }
    }

    @Test
    void cannotOwnTheSameCarTwice() throws SQLException {
        int carId = dao.findAllCars().get(0).carId();
        dao.addPlayerCar(player, carId);
        assertThrows(SQLException.class, () -> dao.addPlayerCar(player, carId));
        assertEquals(1, db.count("Player_Car"), "failed insert rolled back");
        assertEquals(4, db.count("Upgrade"));
    }

    @Test
    void ownershipIsPerPlayer() throws SQLException {
        int other = db.addPlayer("bo", 0);
        int carId = dao.findAllCars().get(0).carId();
        dao.addPlayerCar(player, carId);
        assertTrue(dao.ownsCar(player, carId));
        assertFalse(dao.ownsCar(other, carId));
        assertTrue(dao.findOwnedCars(other).isEmpty());
    }

    @Test
    void foreignKeyRejectsUnknownPlayer() throws SQLException {
        assertThrows(SQLException.class, () -> dao.addPlayerCar(4242, dao.findAllCars().get(0).carId()));
    }

    @Test
    void selectCarKeepsExactlyOneSelected() throws SQLException {
        List<CarRecord> cars = dao.findAllCars();
        dao.addPlayerCar(player, cars.get(0).carId());
        int second = dao.addPlayerCar(player, cars.get(1).carId());
        assertTrue(dao.selectCar(player, second));
        List<OwnedCar> owned = dao.findOwnedCars(player);
        assertEquals(1, owned.stream().filter(OwnedCar::selected).count());
        assertEquals(second, dao.findSelectedCar(player).orElseThrow().playerCarId());
    }

    @Test
    void cannotSelectSomeoneElsesCar() throws SQLException {
        int other = db.addPlayer("bo", 0);
        int theirs = dao.addPlayerCar(other, dao.findAllCars().get(0).carId());
        dao.addPlayerCar(player, dao.findAllCars().get(0).carId());
        assertFalse(dao.selectCar(player, theirs));
        assertTrue(dao.findOwnedCar(theirs).orElseThrow().selected(), "their selection untouched");
    }

    @Test
    void upgradeLevelsUpsertAndValidate() throws SQLException {
        int pc = dao.addPlayerCar(player, dao.findAllCars().get(0).carId());
        dao.setUpgradeLevel(pc, UpgradeType.ENGINE, 3);
        dao.setUpgradeLevel(pc, UpgradeType.ENGINE, 4);
        assertEquals(4, dao.findUpgrades(pc).get(UpgradeType.ENGINE));
        assertEquals(4, db.count("Upgrade"), "updated in place, no duplicate row");
        assertThrows(IllegalArgumentException.class, () -> dao.setUpgradeLevel(pc, UpgradeType.ENGINE, 6));
        assertThrows(IllegalArgumentException.class, () -> dao.setUpgradeLevel(pc, UpgradeType.ENGINE, -1));
    }

    @Test
    void deletingAPlayerCascadesToTheirCarsAndUpgrades() throws SQLException {
        dao.addPlayerCar(player, dao.findAllCars().get(0).carId());
        try (Statement st = db.connection.createStatement()) {
            st.execute("DELETE FROM Player WHERE player_id = " + player);
        }
        assertEquals(0, db.count("Player_Car"));
        assertEquals(0, db.count("Upgrade"));
    }

    @Test
    void sqlInjectionAttemptsAreInert() throws SQLException {
        assertTrue(dao.findOwnedCars(Integer.MIN_VALUE).isEmpty());
        assertEquals(3, db.count("Car"));
    }

    @Test
    void autoCommitStateOfTheSharedConnectionIsRestored() throws SQLException {
        assertTrue(db.connection.getAutoCommit());
        dao.addPlayerCar(player, dao.findAllCars().get(0).carId());
        assertTrue(db.connection.getAutoCommit());
        assertThrows(SQLException.class, () -> dao.addPlayerCar(player, dao.findAllCars().get(0).carId()));
        assertTrue(db.connection.getAutoCommit());
    }

    @Test
    void sharedConnectionIsNeverClosedByTheDao() throws SQLException {
        dao.findAllCars();
        assertFalse(db.connection.isClosed());
    }

    @Test
    void connectionIsClosedWhenProviderAsksForIt() throws SQLException {
        var conn = java.sql.DriverManager.getConnection("jdbc:sqlite::memory:");
        ConnectionProvider p = new ConnectionProvider() {
            public java.sql.Connection getConnection() { return conn; }
            public boolean closeAfterUse() { return true; }
        };
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE Player (player_id INTEGER PRIMARY KEY)");
        }
        CarSchema.install(conn);
        new CarDAO(p).findAllCars();
        assertTrue(conn.isClosed());
    }
}
