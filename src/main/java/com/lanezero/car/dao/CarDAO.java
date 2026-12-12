package com.lanezero.car.dao;

import com.lanezero.car.CarStats;
import com.lanezero.car.CarType;
import com.lanezero.car.UpgradeType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * PERSON 2. Data access for Car, Player_Car and Upgrade only. All SQL is parameterised.
 * Uses the team's shared connection through {@link ConnectionProvider}.
 */
public class CarDAO {

    /** Unit of work that runs inside one DAO-managed transaction. */
    @FunctionalInterface
    public interface TransactionalWork<T> {
        T run(Connection c) throws SQLException;
    }

    @FunctionalInterface
    private interface Work<T> {
        T run(Connection c) throws SQLException;
    }

    private static final String CAR_COLUMNS =
            "c.car_id, c.name, c.class_type, c.max_speed, c.acceleration, c.brake_force, "
                    + "c.steering_rate, c.grip, c.mass, c.price, c.model_id";

    private final ConnectionProvider provider;

    public CarDAO(ConnectionProvider provider) {
        this.provider = java.util.Objects.requireNonNull(provider, "provider");
    }

    // ------------------------------------------------------------------ Car catalogue

    public List<CarRecord> findAllCars() throws SQLException {
        return read(c -> {
            List<CarRecord> list = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT " + CAR_COLUMNS + " FROM Car c ORDER BY c.price, c.car_id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapCar(rs));
                }
            }
            return list;
        });
    }

    public Optional<CarRecord> findCarById(int carId) throws SQLException {
        return read(c -> findCarById(c, carId));
    }

    public Optional<CarRecord> findCarById(Connection c, int carId) throws SQLException {
        {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT " + CAR_COLUMNS + " FROM Car c WHERE c.car_id = ?")) {
                ps.setInt(1, carId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapCar(rs)) : Optional.<CarRecord>empty();
                }
            }
        }
    }

    // ------------------------------------------------------------------ Player_Car

    public List<OwnedCar> findOwnedCars(int playerId) throws SQLException {
        return read(c -> {
            List<OwnedCar> list = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT pc.player_car_id, pc.player_id, pc.is_selected, " + CAR_COLUMNS
                            + " FROM Player_Car pc JOIN Car c ON c.car_id = pc.car_id"
                            + " WHERE pc.player_id = ? ORDER BY pc.player_car_id")) {
                ps.setInt(1, playerId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int playerCarId = rs.getInt("player_car_id");
                        list.add(new OwnedCar(playerCarId, rs.getInt("player_id"), mapCar(rs),
                                rs.getInt("is_selected") == 1, loadUpgrades(c, playerCarId)));
                    }
                }
            }
            return list;
        });
    }

    public Optional<OwnedCar> findOwnedCar(int playerCarId) throws SQLException {
        return read(c -> findOwnedCar(c, playerCarId));
    }

    public Optional<OwnedCar> findOwnedCar(Connection c, int playerCarId) throws SQLException {
        {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT pc.player_car_id, pc.player_id, pc.is_selected, " + CAR_COLUMNS
                            + " FROM Player_Car pc JOIN Car c ON c.car_id = pc.car_id"
                            + " WHERE pc.player_car_id = ?")) {
                ps.setInt(1, playerCarId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.<OwnedCar>empty();
                    }
                    return Optional.of(new OwnedCar(playerCarId, rs.getInt("player_id"), mapCar(rs),
                            rs.getInt("is_selected") == 1, loadUpgrades(c, playerCarId)));
                }
            }
        }
    }

    public Optional<OwnedCar> findSelectedCar(int playerId) throws SQLException {
        for (OwnedCar oc : findOwnedCars(playerId)) {
            if (oc.selected()) {
                return Optional.of(oc);
            }
        }
        return Optional.empty();
    }

    public boolean ownsCar(int playerId, int carId) throws SQLException {
        return read(c -> ownsCar(c, playerId, carId));
    }

    public boolean ownsCar(Connection c, int playerId, int carId) throws SQLException {
        {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM Player_Car WHERE player_id = ? AND car_id = ?")) {
                ps.setInt(1, playerId);
                ps.setInt(2, carId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        }
    }

    /**
     * Adds a car to the player's garage (with all four upgrades at level 0). The player's first car
     * becomes selected automatically.
     * @return the new player_car_id
     */
    public int addPlayerCar(int playerId, int carId) throws SQLException {
        return inTransaction(c -> addPlayerCar(c, playerId, carId));
    }

    /** Same as above but joins the caller's transaction (no commit/rollback here). */
    public int addPlayerCar(Connection c, int playerId, int carId) throws SQLException {
        {
            boolean first;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM Player_Car WHERE player_id = ?")) {
                ps.setInt(1, playerId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    first = rs.getInt(1) == 0;
                }
            }
            int newId;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Player_Car (player_id, car_id, is_selected) VALUES (?, ?, ?)")) {
                ps.setInt(1, playerId);
                ps.setInt(2, carId);
                ps.setInt(3, first ? 1 : 0);
                ps.executeUpdate();
            }
            // last_insert_rowid() works with every SQLite JDBC driver version (getGeneratedKeys does not)
            try (PreparedStatement ps = c.prepareStatement("SELECT last_insert_rowid()");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                newId = rs.getInt(1);
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Upgrade (player_car_id, upgrade_type, level) VALUES (?, ?, 0)")) {
                for (UpgradeType t : UpgradeType.values()) {
                    ps.setInt(1, newId);
                    ps.setString(2, t.name());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            return newId;
        }
    }

    /** Marks exactly one of the player's cars as selected. @return false if it is not the player's car. */
    public boolean selectCar(int playerId, int playerCarId) throws SQLException {
        return inTransaction(c -> {
            try (PreparedStatement check = c.prepareStatement(
                    "SELECT 1 FROM Player_Car WHERE player_car_id = ? AND player_id = ?")) {
                check.setInt(1, playerCarId);
                check.setInt(2, playerId);
                try (ResultSet rs = check.executeQuery()) {
                    if (!rs.next()) {
                        return false;
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE Player_Car SET is_selected = CASE WHEN player_car_id = ? THEN 1 ELSE 0 END "
                            + "WHERE player_id = ?")) {
                ps.setInt(1, playerCarId);
                ps.setInt(2, playerId);
                ps.executeUpdate();
            }
            return true;
        });
    }

    // ------------------------------------------------------------------ Upgrade

    public Map<UpgradeType, Integer> findUpgrades(int playerCarId) throws SQLException {
        return read(c -> loadUpgrades(c, playerCarId));
    }

    /** Inserts or updates the level of one upgrade (0..UpgradeType.MAX_LEVEL). */
    public void setUpgradeLevel(int playerCarId, UpgradeType type, int level) throws SQLException {
        if (level < 0 || level > UpgradeType.MAX_LEVEL) {
            throw new IllegalArgumentException("Upgrade level out of range: " + level);
        }
        inTransaction(c -> {
            setUpgradeLevel(c, playerCarId, type, level);
            return null;
        });
    }

    /** Joins the caller's transaction (no commit/rollback here). */
    public void setUpgradeLevel(Connection c, int playerCarId, UpgradeType type, int level) throws SQLException {
        if (level < 0 || level > UpgradeType.MAX_LEVEL) {
            throw new IllegalArgumentException("Upgrade level out of range: " + level);
        }
        {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE Upgrade SET level = ? WHERE player_car_id = ? AND upgrade_type = ?")) {
                ps.setInt(1, level);
                ps.setInt(2, playerCarId);
                ps.setString(3, type.name());
                if (ps.executeUpdate() == 0) {
                    try (PreparedStatement ins = c.prepareStatement(
                            "INSERT INTO Upgrade (player_car_id, upgrade_type, level) VALUES (?, ?, ?)")) {
                        ins.setInt(1, playerCarId);
                        ins.setString(2, type.name());
                        ins.setInt(3, level);
                        ins.executeUpdate();
                    }
                }
            }
        }
    }

    /**
     * Runs {@code work} atomically: commit on success, rollback on any exception. GarageService uses this so
     * "pay credits + add car / raise upgrade" is ONE transaction (credits are deducted through the
     * {@code Connection}-aware CreditsGateway on the same connection).
     */
    public <T> T executeInTransaction(TransactionalWork<T> work) throws SQLException {
        return inTransaction(work::run);
    }

    // ------------------------------------------------------------------ internals

    private static Map<UpgradeType, Integer> loadUpgrades(Connection c, int playerCarId) throws SQLException {
        Map<UpgradeType, Integer> map = new EnumMap<>(UpgradeType.class);
        for (UpgradeType t : UpgradeType.values()) {
            map.put(t, 0);
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT upgrade_type, level FROM Upgrade WHERE player_car_id = ?")) {
            ps.setInt(1, playerCarId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(UpgradeType.valueOf(rs.getString("upgrade_type")), rs.getInt("level"));
                }
            }
        }
        return map;
    }

    private static CarRecord mapCar(ResultSet rs) throws SQLException {
        CarStats stats = new CarStats(rs.getDouble("max_speed"), rs.getDouble("acceleration"),
                rs.getDouble("brake_force"), rs.getDouble("steering_rate"), rs.getDouble("grip"),
                rs.getDouble("mass"));
        return new CarRecord(rs.getInt("car_id"), rs.getString("name"),
                CarType.valueOf(rs.getString("class_type")), stats, rs.getInt("price"),
                rs.getString("model_id"));
    }

    private <T> T read(Work<T> work) throws SQLException {
        Connection c = provider.getConnection();
        try {
            return work.run(c);
        } finally {
            release(c);
        }
    }

    private <T> T inTransaction(Work<T> work) throws SQLException {
        Connection c = provider.getConnection();
        boolean previous = c.getAutoCommit();
        try {
            c.setAutoCommit(false);
            T result = work.run(c);
            c.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            try {
                c.setAutoCommit(previous);
            } finally {
                release(c);
            }
        }
    }

    private void release(Connection c) throws SQLException {
        if (provider.closeAfterUse()) {
            c.close();
        }
    }
}
