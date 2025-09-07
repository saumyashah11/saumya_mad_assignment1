package com.fahim.geminiapistarter;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;

public class PreferencesManager {
    private static final String PREF_NAME = "GeminiAppPrefs";
    private static final String KEY_USER_PREFERENCES = "user_preferences";
    private static final String KEY_FIRST_RUN = "first_run";
    private static final String KEY_DARK_MODE = "dark_mode"; // <-- Added for quick access

    private final SharedPreferences sharedPreferences;
    private final Gson gson;

    public PreferencesManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        gson = new Gson();
    }

    // ---------- User Preferences ----------
    public UserPreferences getUserPreferences() {
        String json = sharedPreferences.getString(KEY_USER_PREFERENCES, null);
        if (json != null) {
            return gson.fromJson(json, UserPreferences.class);
        }
        return new UserPreferences();
    }

    public void saveUserPreferences(UserPreferences preferences) {
        String json = gson.toJson(preferences);
        sharedPreferences.edit()
                .putString(KEY_USER_PREFERENCES, json)
                .putBoolean(KEY_DARK_MODE, preferences.isUseDarkTheme()) // keep in sync
                .apply();
    }

    // ---------- Dark Mode Only ----------
    public boolean isDarkModeEnabled() {
        return sharedPreferences.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkModeEnabled(boolean enabled) {
        sharedPreferences.edit().putBoolean(KEY_DARK_MODE, enabled).apply();

        // also sync into UserPreferences for consistency
        UserPreferences prefs = getUserPreferences();
        prefs.setUseDarkTheme(enabled);
        saveUserPreferences(prefs);
    }

    // ---------- First Run ----------
    public boolean isFirstRun() {
        return sharedPreferences.getBoolean(KEY_FIRST_RUN, true);
    }

    public void setFirstRunCompleted() {
        sharedPreferences.edit().putBoolean(KEY_FIRST_RUN, false).apply();
    }
}

