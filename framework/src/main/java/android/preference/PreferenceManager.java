package android.preference;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Tartine: the legacy preference store entry points. The default preferences
 * file follows AOSP's {@code <package>_preferences} naming and lives in the
 * app-data mount through {@link Context#getSharedPreferences}.
 */
public class PreferenceManager {

    public static final String KEY_HAS_SET_DEFAULT_VALUES =
            "_has_set_default_values";
    public static final int NO_ID = -1;

    public PreferenceManager() {
    }

    public static SharedPreferences getDefaultSharedPreferences(
            Context context) {
        return context.getSharedPreferences(
                getDefaultSharedPreferencesName(context),
                getDefaultSharedPreferencesMode());
    }

    public static String getDefaultSharedPreferencesName(Context context) {
        return context.getPackageName() + "_preferences";
    }

    public static int getDefaultSharedPreferencesMode() {
        return Context.MODE_PRIVATE;
    }

    public static void setDefaultValues(Context context, int resId,
            boolean readAgain) {
    }
}
