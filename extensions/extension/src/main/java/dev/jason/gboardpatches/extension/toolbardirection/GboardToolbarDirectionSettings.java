package dev.jason.gboardpatches.extension.toolbardirection;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;

import dev.jason.gboardpatches.extension.settings.GboardPatchesSettings;

public final class GboardToolbarDirectionSettings {
    public static final String PREF_KEY_ENABLED = "pref_fixed_toolbar_direction_enabled";
    public static final String PREF_KEY_DIRECTION = "pref_fixed_toolbar_direction_value";
    public static final String DIRECTION_LTR = "ltr";
    public static final String DIRECTION_RTL = "rtl";
    // Selecting the patch is the opt-in; the toggle lets the user turn it back off.
    public static final boolean DEFAULT_ENABLED = true;
    public static final String DEFAULT_DIRECTION = DIRECTION_LTR;

    private GboardToolbarDirectionSettings() {}

    /** Immutable runtime view of the two preferences. */
    public static final class Snapshot {
        public static final Snapshot STOCK = new Snapshot(false, DEFAULT_DIRECTION);

        public final boolean enabled;
        public final String direction;

        Snapshot(boolean enabled, String direction) {
            this.enabled = enabled;
            this.direction = normalizeDirection(direction);
        }

        public int layoutDirection() {
            return DIRECTION_RTL.equals(direction)
                    ? View.LAYOUT_DIRECTION_RTL
                    : View.LAYOUT_DIRECTION_LTR;
        }
    }

    public static String normalizeDirection(Object value) {
        if (value instanceof String text && DIRECTION_RTL.equalsIgnoreCase(text.trim())) {
            return DIRECTION_RTL;
        }
        return DIRECTION_LTR;
    }

    public static boolean readEnabled(SharedPreferences preferences) {
        if (preferences == null) return DEFAULT_ENABLED;
        Object value = preferences.getAll().get(PREF_KEY_ENABLED);
        if (value instanceof Boolean flag) return flag;
        if (value instanceof String text) {
            if ("true".equalsIgnoreCase(text)) return true;
            if ("false".equalsIgnoreCase(text)) return false;
        }
        return DEFAULT_ENABLED;
    }

    public static String readDirection(SharedPreferences preferences) {
        if (preferences == null) return DEFAULT_DIRECTION;
        return normalizeDirection(preferences.getAll().get(PREF_KEY_DIRECTION));
    }

    public static Snapshot readSnapshot(SharedPreferences preferences) {
        if (preferences == null) return Snapshot.STOCK;
        return new Snapshot(readEnabled(preferences), readDirection(preferences));
    }

    /** Settings-UI read; {@code null} when the settings store is unavailable. */
    public static Snapshot read(Context context) {
        try {
            SharedPreferences preferences = GboardPatchesSettings.preferencesOrNull(context);
            return preferences == null ? null : readSnapshot(preferences);
        } catch (Throwable unavailable) { return null; }
    }

    public static boolean writeEnabled(Context context, boolean enabled) {
        try {
            SharedPreferences preferences = GboardPatchesSettings.preferencesOrNull(context);
            return preferences != null
                    && preferences.edit().putBoolean(PREF_KEY_ENABLED, enabled).commit();
        } catch (Throwable unavailable) { return false; }
    }

    public static boolean writeDirection(Context context, String direction) {
        try {
            SharedPreferences preferences = GboardPatchesSettings.preferencesOrNull(context);
            return preferences != null && preferences.edit()
                    .putString(PREF_KEY_DIRECTION, normalizeDirection(direction)).commit();
        } catch (Throwable unavailable) { return false; }
    }
}
