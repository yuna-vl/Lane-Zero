package com.lanezero.car.ui;

/**
 * PERSON 2. Screen ids used by my screens' navigation hooks.
 * <ul>
 *   <li>Registered by Person 2 (FXML in this package): {@link #MAIN_MENU}, {@link #GARAGE}, {@link #SETTINGS}.</li>
 *   <li>Owned by others (only navigated TO): {@link #TRACK_SELECT} (Person 1), {@link #LEADERBOARD} (Person 3),
 *       {@link #DASHBOARD} (Person 4). If the team's ids differ, change the constants here or translate in the
 *       NavigationHooks adapter - nothing else needs to change.</li>
 * </ul>
 */
public final class ScreenIds {

    public static final String MAIN_MENU = "main-menu";
    public static final String GARAGE = "garage";
    public static final String SETTINGS = "settings";

    public static final String TRACK_SELECT = "track-select";
    public static final String LEADERBOARD = "leaderboard";
    public static final String DASHBOARD = "dashboard";

    /** FXML resource paths for ScreenManager registration. */
    public static final String MAIN_MENU_FXML = "/fxml/MainMenu.fxml";
    public static final String GARAGE_FXML = "/fxml/Garage.fxml";
    public static final String SETTINGS_FXML = "/fxml/Settings.fxml";

    private ScreenIds() {
    }
}
