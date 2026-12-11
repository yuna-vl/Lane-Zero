# Lane Zero

A 3D desktop car racing game built in Java 21 with JavaFX 21 and SQLite (JDBC), featuring a garage, upgrades, Arcade and Simulation driving modes, AI opponents, and a race-record leaderboard.

## Prerequisites

- **JDK 21** (e.g., Eclipse Temurin 21) — every team member must have JDK 21 installed and available on `PATH` (verify with `java -version`).
- No separate Maven or database installation is required; the project uses the included Maven Wrapper (`./mvnw`) and embedded SQLite (`sqlite-jdbc`).

## Run and Test

Run all unit tests:

```bash
./mvnw clean test
```

Launch the application:

```bash
./mvnw javafx:run
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Package Ownership

| Package | Owner | Scope |
|---|---|---|
| `com.lanezero.model` | Shared (all 4) | Shared interfaces and data records (changed only by team agreement) |
| `com.lanezero.engine` | Member 1 | Game loop, 3D scene, camera, input, track, `TrackDAO` |
| `com.lanezero.car` | Member 2 | Cars, `ArcadeMode`, `CarDAO`, `GarageService` |
| `com.lanezero.race` | Member 3 | Collisions, checkpoints, `RaceManager`, `SimulationMode`, effects, `RaceDAO`, `LeaderboardService` |
| `com.lanezero.ai` | Member 4 | `AIController` |
| `com.lanezero.ui` | Member 4 | HUD, `ScreenManager`, `ThemeLoader`, login screens |
| `com.lanezero.db` | Member 4 | `DatabaseManager`, `PlayerDAO`, `AuthService` |

See [CONTRIBUTING.md](CONTRIBUTING.md) for branching and pull request rules.
