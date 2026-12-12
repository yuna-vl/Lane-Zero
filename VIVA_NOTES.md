# Lane Zero — Member 4 Viva Notes

Plain-English guide to every Member 4 class, step-by-step execution traces, and common viva questions.

---

## 1. Plain-English Class Explanations

### Database & Auth (`com.lanezero.db`)

- **`DatabaseManager`** — A Singleton that manages connections to the SQLite file `lanezero.db`. On startup, it reads `src/main/resources/schema.sql` and creates the `Player` table if it does not exist yet. It also provides `createForTesting(path)` so unit tests run against a temporary database instead of `lanezero.db`.
- **`Player`** — A plain Java data class representing one row in the `Player` table (`id`, `username`, `displayName`, `passwordHash`, `salt`, `credits`, `createdAt`).
- **`PlayerDAO`** — The Data Access Object for the `Player` table. It runs `insert`, `findByUsername`, and `updateCredits` using JDBC `PreparedStatement` only.
- **`AuthService`** — Handles `register`, `login`, `logout`, input validation, and password security. It generates a 16-byte random salt (`SecureRandom`), hashes passwords with `PBKDF2WithHmacSHA256` (120,000 iterations, 256-bit key), and verifies hashes in constant time.
- **`CurrentPlayer`** — A static session holder (`id`, `name`, `credits`) populated when `login` succeeds and cleared when the user logs out (`// TEMP: replace later` if the team standardizes on `com.lanezero.model.PlayerSession`).
- **Custom Exceptions (`InvalidInputException`, `DuplicateUsernameException`, `InvalidLoginException`, `DatabaseException`)** — Checked exceptions carrying plain-English messages that the UI can display directly to the player instead of showing stack traces.

### User Interface (`com.lanezero.ui`)

- **`ThemeLoader`** — Loads the four bundled Barlow `.ttf` fonts from `src/main/resources/fonts` (safely falling back to the system `"System"` font if any file is missing) and attaches `src/main/resources/css/lanezero.css` to a JavaFX `Scene`.
- **`RacingBackground`** — Draws the shared animated desktop backdrop behind Login, Registration, and Dashboard: a dark-blue-to-black gradient, soft yellow horizon glow, converging perspective road with moving center dashes (`Timeline`), and drifting diagonal yellow speed streaks (`TranslateTransition`).
- **`ScreenManager`** — A Singleton that owns the single 1280×720 resizable desktop `Stage` (minimum 1024×640, centered on screen), swaps FXML screens inside the shared root over `RacingBackground`, plays a `FadeTransition` on screen entry, and handles `Enter` and `Escape` keyboard shortcuts.
- **`PasswordFieldSupport`** — Shared helper for password fields: binds a masked `PasswordField` and unmasked `TextField` to the same text for the show/hide eye icon toggle, and scores password strength (`NONE`, `WEAK`, `OKAY`, `STRONG`) while typing on registration.
- **`LoginController`** — Handles user sign-in on `login.fxml`, toggles password visibility, shows success/error messages with an icon, and switches to registration or the dashboard.
- **`RegisterController`** — Handles account creation on `register.fxml`, checks that both password fields match, updates the coloured password-strength bar while typing, shows custom validation/duplicate-username errors, and returns to login on success.
- **`DashboardController`** — Displays `"Welcome back, <name>"`, the top bar with player name, credits badge, and Logout button, and a 2×2 grid of cards (`Race`, `Garage`, `Leaderboard`, `Settings`) that display `"Coming soon"` until those screens are built.
- **`Launcher`** — Standalone JavaFX `Application` entry point (`main`) to launch and test Member 4's login, registration, and dashboard screens independently.
- **`RaceSnapshot`** *(TEMP)* — Record holding live race HUD fields (`speed`, `lap`, `totalLaps`, `position`, `totalCars`, `timeSeconds`, `nitro`) until teammates confirm the shared model (`// TEMP: replace later`).
- **`FakeSnapshotGenerator`** — Produces smooth, bounded fake telemetry values (speed oscillations, lap progress, changing positions, draining/refilling nitro) for testing the HUD without the 3D engine.
- **`RaceHud`** — Transparent JavaFX overlay showing speed, 12-segment rev strip, lap counter, race position, formatted timer, `Path` track outline mini-map with a moving player dot, and nitro bar, updated through a single `update(RaceSnapshot)` method.
- **`StartLights`** — Five-light starting gantry built with JavaFX `Circle`s and a `Timeline` that turns all 5 lights red one by one, switches them to green, fires an `onRaceStart` callback, and hides the gantry.
- **`HudDemo`** — Standalone JavaFX `Application` showing `RaceHud`, `FakeSnapshotGenerator`, and `StartLights` over a dark background.

### AI Opponent (`com.lanezero.ai`)

- **`AIModels`** *(TEMP)* — Holds the temporary AI records (`Waypoint`, `AICommand`, `AICarState`, each marked `// TEMP: replace later`) and `loadWaypoints(Path)` to read `"x,y"` lines from a text file.
- **`Difficulty`** — Enum (`EASY`, `MEDIUM`, `HARD`) setting top speed, steering accuracy, mistake chance, mistake wobble size, and whether nitro is allowed.
- **`AIController`** — Pure-Java AI driver (no JavaFX dependency). `update(AICarState, deltaTime)` follows track waypoints, steers smoothly, brakes before sharp turns, switches waypoints when within reach, uses a seeded `Random` for repeatable behavior, and runs a reverse-and-re-aim recovery maneuver if stuck for ~1.5 seconds.
- **`AISimulation`** — Tiny 2D car physics loop that applies `AICommand`s (acceleration, braking/reverse, drag, turning) and builds an oval track for testing and demos.
- **`AIDemo`** — Console program (`main`) that drives a simulated car for one full lap around an oval track and prints telemetry progress.

---

## 2. Step-by-Step Traces

### Register: Button Click -> Database Row

1. The user fills in Username, Display Name, Password, and Confirm Password in `register.fxml` and clicks **CREATE ACCOUNT** (or presses `Enter`).
2. JavaFX invokes `RegisterController.handleRegister()`.
3. `RegisterController` clears any previous error and checks that `password` matches `confirmPassword` (if not, it shows `"Passwords do not match."`).
4. `RegisterController` calls `authService.register(username, displayName, password)`.
5. `AuthService.register(...)`:
   - Trims and validates `username` (3–20 chars, no spaces), `displayName` (non-empty), and `password` (at least 6 chars), throwing `InvalidInputException` if invalid.
   - Calls `playerDAO.findByUsername(cleanUsername)` to check if the username already exists, throwing `DuplicateUsernameException` if found.
   - Generates a 16-byte random salt (`SecureRandom`, Base64-encoded) and hashes the password with `PBKDF2WithHmacSHA256` (120,000 iterations, 256-bit key).
   - Creates a `Player` object with `5000` default credits and current ISO timestamp, then passes it to `playerDAO.insert(newPlayer)`.
6. `PlayerDAO.insert(player)` opens a connection from `DatabaseManager`, prepares `INSERT INTO Player (...) VALUES (?, ?, ?, ?, ?, ?)` with `PreparedStatement`, binds all 6 values safely, executes the update, reads the auto-generated `id`, and returns the saved `Player`.
7. Back in `RegisterController`, `ScreenManager.getInstance().showLoginWithMessage(...)` switches to `login.fxml` and displays `"Account created! Sign in with your new credentials."`.

### Login: Button Click -> Dashboard

1. The user enters Username and Password in `login.fxml` and clicks **SIGN IN** (or presses `Enter`).
2. JavaFX invokes `LoginController.handleLogin()`.
3. `LoginController` calls `authService.login(username, password)`.
4. `AuthService.login(...)`:
   - Checks that neither field is blank (otherwise throws `InvalidInputException`).
   - Calls `playerDAO.findByUsername(cleanUsername)` via a `PreparedStatement` `SELECT ... WHERE username = ?`. If no row exists, throws `InvalidLoginException("Invalid username or password.")`.
   - Re-computes the PBKDF2 hash using the candidate password and the stored `salt`, then compares the bytes with `MessageDigest.isEqual(...)`. If it does not match, throws `InvalidLoginException`.
   - Calls `CurrentPlayer.set(player.getId(), player.getDisplayName(), player.getCredits())`.
5. `LoginController` calls `ScreenManager.getInstance().showDashboard()`, which fades in `dashboard.fxml` showing `"Welcome back, <name>"` and the player's credits.

---

## 3. Viva Questions & Simple Answers

1. **How does the waypoint-following algorithm work?**
   - Check the distance from the car to the current waypoint; if within the reach radius (`5.0` units), advance to the next waypoint (wrapping around at the end of the lap).
   - Compute the angle from the car to the target (`Math.atan2(dy, dx)`) and subtract the car's current heading, normalized to `[-PI, +PI]`. Positive means turn left (`steer > 0`), negative means turn right (`steer < 0`).
   - Scale steering by `Difficulty` accuracy (plus small seeded random mistakes on easier levels).
   - Reduce speed / apply brakes if the current or upcoming turn angle is sharp (`> 0.75 rad`), and enable nitro on straightaways when allowed.
   - **Collision recovery:** If the car's speed stays below `1.2` for `1.5` seconds while far from the waypoint, reverse while counter-steering (`0.75s`) to swing the nose around, pull forward re-aimed (`0.5s`), and then resume normal driving.

2. **How does JavaFX event handling work in our screens?**
   - FXML attributes like `onAction="#handleLogin"` link button clicks and `Enter` in text fields directly to `@FXML` controller methods.
   - `ScreenManager` attaches a scene-wide `EventFilter` for `KeyEvent.KEY_PRESSED` so `Escape` always navigates back and `Enter` fires whichever `Button` currently has keyboard focus.
   - Animations use JavaFX `Timeline` (for `RacingBackground` road dashes and `StartLights`), `TranslateTransition` (speed streaks), `FadeTransition` (screen entry), and `AnimationTimer` (`HudDemo`).

3. **Why separate FXML and CSS?**
   - FXML defines structure and layout (`VBox`, `HBox`, `GridPane`, `TextField`, `Button`) without cluttering Java code.
   - `lanezero.css` defines all colors once in `.root` (`-bg`, `-panel`, `-text`, `-text-dim`, `-accent`, `-danger`, `-success`) and styles controls consistently, including `:hover`, `:pressed`, and the yellow `:focused` border/glow.

4. **Why use the Singleton pattern for `DatabaseManager` and `ScreenManager`?**
   - There should only be one central database manager configuring `lanezero.db` and one screen manager controlling the primary `Stage`. A private constructor and synchronized `getInstance()` guarantee only one shared instance exists.

5. **Why use custom exceptions instead of generic `Exception` or printing stack traces?**
   - Specific exceptions (`InvalidInputException`, `InvalidLoginException`, `DuplicateUsernameException`, `DatabaseException`) let controllers distinguish between bad input, wrong credentials, duplicate usernames, and database failures, and show a clean message directly in the UI error label.

6. **Why use a random salt and PBKDF2 for password hashing?**
   - **Random salt (16 bytes via `SecureRandom`):** Ensures two players with the exact same password produce completely different hashes, defeating precomputed rainbow tables.
   - **PBKDF2WithHmacSHA256 (120,000 iterations):** Deliberately slows down brute-force guessing attacks.
   - **`MessageDigest.isEqual`:** Compares hashes in constant time so attackers cannot infer matching prefix bytes from response timing.

7. **Where and why do we use lambdas?**
   - Lambdas keep short callbacks concise and readable without anonymous inner classes—for example `KeyFrame` handlers in `StartLights`/`RacingBackground`, `textProperty().addListener(...)` for the registration password-strength bar, `Platform.runLater(screenRoot::requestFocus)`, and `screenHost` keyboard event filters.

8. **Why use JDBC `PreparedStatement` instead of string concatenation?**
   - Putting user input directly into SQL strings allows SQL injection (e.g. `' OR '1'='1`). `PreparedStatement` sends the SQL template separately with `?` placeholders and binds each parameter safely with `setString`/`setInt`, while `try-with-resources` guarantees connections and statements always close.
