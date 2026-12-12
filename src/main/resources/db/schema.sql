-- Lane Zero SQLite schema
-- Tables will be added here in Week 4.

-- =====================================================================================
-- PERSON 2 SCHEMA ADDITIONS (tables: Car, Player_Car, Upgrade)
-- Safe to run repeatedly (IF NOT EXISTS / INSERT OR IGNORE).
--
-- DEPENDENCY (Person 4): Player(player_id INTEGER PRIMARY KEY). The Player table must be
-- created BEFORE inserting rows into Player_Car when PRAGMA foreign_keys = ON.
-- =====================================================================================

CREATE TABLE IF NOT EXISTS Car (
    car_id         INTEGER PRIMARY KEY AUTOINCREMENT,
    name           TEXT    NOT NULL UNIQUE,
    class_type     TEXT    NOT NULL CHECK (class_type IN ('SPORTS', 'MUSCLE', 'SUPER')),
    max_speed      REAL    NOT NULL CHECK (max_speed > 0),
    acceleration   REAL    NOT NULL CHECK (acceleration > 0),
    brake_force    REAL    NOT NULL CHECK (brake_force > 0),
    steering_rate  REAL    NOT NULL CHECK (steering_rate > 0),
    grip           REAL    NOT NULL CHECK (grip > 0),
    mass           REAL    NOT NULL CHECK (mass > 0),
    price          INTEGER NOT NULL DEFAULT 0 CHECK (price >= 0),
    model_id       TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS Player_Car (
    player_car_id  INTEGER PRIMARY KEY AUTOINCREMENT,
    player_id      INTEGER NOT NULL,
    car_id         INTEGER NOT NULL,
    is_selected    INTEGER NOT NULL DEFAULT 0 CHECK (is_selected IN (0, 1)),
    purchased_at   TEXT    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (player_id, car_id),
    FOREIGN KEY (player_id) REFERENCES Player (player_id) ON DELETE CASCADE,
    FOREIGN KEY (car_id)    REFERENCES Car (car_id)
);

CREATE TABLE IF NOT EXISTS Upgrade (
    upgrade_id     INTEGER PRIMARY KEY AUTOINCREMENT,
    player_car_id  INTEGER NOT NULL,
    upgrade_type   TEXT    NOT NULL CHECK (upgrade_type IN ('ENGINE', 'BRAKES', 'TYRES', 'NITRO')),
    level          INTEGER NOT NULL DEFAULT 0 CHECK (level BETWEEN 0 AND 5),
    UNIQUE (player_car_id, upgrade_type),
    FOREIGN KEY (player_car_id) REFERENCES Player_Car (player_car_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_player_car_player ON Player_Car (player_id);

-- Seed catalogue (stats must equal the *.DEFAULT_STATS constants).
INSERT OR IGNORE INTO Car (name, class_type, max_speed, acceleration, brake_force, steering_rate, grip, mass, price, model_id)
VALUES ('Apex GT',   'SPORTS', 68.0, 21.0, 36.0, 2.3, 5.5, 1250.0,     0, 'sports_car');
INSERT OR IGNORE INTO Car (name, class_type, max_speed, acceleration, brake_force, steering_rate, grip, mass, price, model_id)
VALUES ('Brutus V8', 'MUSCLE', 64.0, 27.0, 30.0, 1.9, 3.6, 1700.0,  8000, 'muscle_car');
INSERT OR IGNORE INTO Car (name, class_type, max_speed, acceleration, brake_force, steering_rate, grip, mass, price, model_id)
VALUES ('Vanta X1',  'SUPER',  82.0, 29.0, 44.0, 2.5, 6.8, 1350.0, 20000, 'super_car');
