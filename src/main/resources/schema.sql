-- Lane Zero SQLite schema (Member 4: Player table)
CREATE TABLE IF NOT EXISTS Player (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT UNIQUE NOT NULL,
    display_name TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    salt TEXT NOT NULL,
    credits INTEGER NOT NULL DEFAULT 5000,
    created_at TEXT NOT NULL
);
