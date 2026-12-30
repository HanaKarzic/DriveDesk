package ba.unze.drivedesk.drivedesk.service;

import java.util.prefs.Preferences;

/** Persists user interface preferences (such as Dark Mode) across restarts. */
public final class UserSettings {
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(UserSettings.class);
    private static final String KEY_DARK_MODE = "dark-mode";

    private UserSettings() { }

    public static boolean isDarkMode() {
        return PREFERENCES.getBoolean(KEY_DARK_MODE, false);
    }

    public static void setDarkMode(boolean enabled) {
        PREFERENCES.putBoolean(KEY_DARK_MODE, enabled);
    }
}
