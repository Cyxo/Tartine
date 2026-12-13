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

    private final java.util.List<Preference> mPreferences =
            new java.util.ArrayList<>();
    private final Context mContext;
    private String mSharedPreferencesName;
    private int mSharedPreferencesMode = Context.MODE_PRIVATE;

    public PreferenceManager(Context context) {
        mContext = context;
        mSharedPreferencesName = getDefaultSharedPreferencesName(context);
    }

    public PreferenceManager() {
        mContext = null;
    }

    public void setSharedPreferencesName(String name) {
        mSharedPreferencesName = name;
    }

    public void setSharedPreferencesMode(int mode) {
        mSharedPreferencesMode = mode;
    }

    public SharedPreferences getSharedPreferences() {
        return mContext == null ? null
                : mContext.getSharedPreferences(
                        mSharedPreferencesName == null
                                ? getDefaultSharedPreferencesName(mContext)
                                : mSharedPreferencesName,
                        mSharedPreferencesMode);
    }

    public boolean addPreference(Preference preference) {
        preference.setPreferenceManager(this);
        return mPreferences.add(preference);
    }

    public Preference findPreference(CharSequence key) {
        for (Preference preference : mPreferences) {
            if (key != null && key.toString().equals(preference.getKey())) {
                return preference;
            }
        }
        return null;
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
