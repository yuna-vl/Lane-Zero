# Pull Request Notes — Member 4 (`feature/m4-ai` -> `develop`)

## Summary of Changes

Implements the complete Member 4 slice for **Lane Zero** (database/authentication, desktop UI shell, race HUD, and waypoint AI) while keeping `com.lanezero.model`, `Main.java`, `pom.xml`, `main`, and `develop` untouched.

### 1. Database & Authentication (`com.lanezero.db`, `src/main/resources/schema.sql`, `.gitignore`)
- Added `schema.sql` defining the `Player` table (`id`, `username`, `display_name`, `password_hash`, `salt`, `credits DEFAULT 5000`, `created_at`) and added `lanezero.db` to `.gitignore`.
- Implemented `DatabaseManager` (Singleton opening `lanezero.db` and executing `/schema.sql` at startup, with `createForTesting(...)` for isolated `@TempDir` tests).
- Implemented `Player`, `PlayerDAO` (`insert`, `findByUsername`, `updateCredits` using `PreparedStatement` only), `CurrentPlayer` session holder, `AuthService` (`PBKDF2WithHmacSHA256`, 120,000 iterations, 16-byte `SecureRandom` salt, constant-time verification, input validation), and user-facing custom exceptions (`InvalidInputException`, `DuplicateUsernameException`, `InvalidLoginException`, `DatabaseException`).
- Added 8 JUnit 5 tests in `AuthServiceTest` using temporary SQLite databases.

### 2. Desktop UI Shell & Theme (`com.lanezero.ui`, `src/main/resources/css`, `fonts`, `fxml`)
- Bundled Barlow TTF fonts (`Regular`, `Medium`, `SemiBold`, `Bold`) and `ThemeLoader` with safe `"System"` fallback.
- Created `lanezero.css` using looked-up variables in `.root`, dark glass cards, normal-sized `PasswordField` dots, hover/press/focus states, and yellow (`-accent` `#FFC400`) focus outlines.
- Built `RacingBackground` (dark-blue-to-black gradient, horizon glow, converging perspective road, animated road dashes, diagonal speed streaks) shared across all screens.
- Built `ScreenManager` (1280×720 centered, resizable, min 1024×640, screen fade-in, `Tab`/`Shift+Tab`, `Enter`, `Escape`).
- Built split-layout `login.fxml` + `LoginController`, `register.fxml` + `RegisterController` (show/hide toggles for password & confirm password, live password-strength bar), `dashboard.fxml` + `DashboardController` (top bar with credits badge & Logout, 2×2 card grid with `"Coming soon"` placeholders), `PasswordFieldSupport`, and standalone `Launcher`.

### 3. Race HUD & Start Lights (`com.lanezero.ui`)
- Built `RaceHud` (speed, 12-segment rev strip, lap counter, position, timer, `Path` track mini-map with moving player dot, nitro bar, single `update(RaceSnapshot)` entry point).
- Built `StartLights` (5-light red countdown -> green + start callback), `FakeSnapshotGenerator`, TEMP `RaceSnapshot`, and standalone `HudDemo`.
- Added `UiComponentsTest` covering CSS parsing (zero errors), FXML loading across all 3 screens, `ThemeLoader`, `PasswordFieldSupport`, and `FakeSnapshotGenerator`.

### 4. AI Controller & Simulation (`com.lanezero.ai`)
- Built `AIController` (no JavaFX dependency) with waypoint following, angle normalization, sharp-corner braking, difficulty scaling (`EASY`, `MEDIUM`, `HARD` with seeded `Random`), and collision recovery (reverse + re-aim after ~1.5s stopped).
- Built `AIModels` (TEMP `Waypoint`, `AICommand`, `AICarState` + `"x,y"` file loader), `AISimulation`, `AIDemo` console lap runner, and 5 JUnit 5 tests in `AIControllerTest`.

---

## How to Test

Ensure JDK 21 is active (`C:\Program Files\Java\jdk-21.0.13.1`):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21.0.13.1'
$env:PATH = 'C:\Program Files\Java\jdk-21.0.13.1\bin;' + $env:PATH

# Run all unit tests and package
.\mvnw.cmd clean package

# Launch Login / Register / Dashboard UI
.\mvnw.cmd javafx:run "-Djavafx.mainClass=com.lanezero.ui.Launcher"

# Launch Race HUD + StartLights Demo
.\mvnw.cmd javafx:run "-Djavafx.mainClass=com.lanezero.ui.HudDemo"

# Run console AI lap demo
java -cp target\classes com.lanezero.ai.AIDemo
```

---

## What Other Members Need to Know (TEMP Stand-Ins & Integration Points)

All temporary stand-ins are marked with `// TEMP: replace later` and should be swapped once `com.lanezero.model` formats are finalized:

1. **`com.lanezero.db.CurrentPlayer`** (`src/main/java/com/lanezero/db/CurrentPlayer.java`) — can be aligned with `com.lanezero.model.PlayerSession` if the team prefers passing `PlayerSession` objects instead of static session state.
2. **`com.lanezero.ui.RaceSnapshot`** (`src/main/java/com/lanezero/ui/RaceSnapshot.java`) — temporary record (`timeSeconds` as `double` instead of `elapsedMs` as `long` in `com.lanezero.model.RaceSnapshot`). Member 3 can call `raceHud.update(snapshot)` once aligned.
3. **`com.lanezero.ai.AIModels`** (`src/main/java/com/lanezero/ai/AIModels.java`) — temporary `Waypoint`, `AICommand`, and `AICarState` records (compare against `com.lanezero.model.Waypoint`, `InputCommand`, and `CarState`).
4. **Database Schema (`src/main/resources/schema.sql`)** — currently defines only Member 4's `Player` table; Members 1–3 can add their tables (`Track`, `Car`, `RaceRecord`, etc.) here or in `src/main/resources/db/schema.sql` as agreed.
