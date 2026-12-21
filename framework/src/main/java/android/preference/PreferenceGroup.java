package android.preference;

import android.content.Context;
import android.util.AttributeSet;
import java.util.ArrayList;
import java.util.List;

/** Tartine: a preference container, mirroring the AOSP group surface. */
public class PreferenceGroup extends Preference {

    private final List<Preference> mChildren = new ArrayList<>();

    public PreferenceGroup(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void addPreference(Preference preference) {
        mChildren.add(preference);
        if (getPreferenceManager() != null) {
            preference.setPreferenceManager(getPreferenceManager());
        }
    }

    public boolean removePreference(Preference preference) {
        return mChildren.remove(preference);
    }

    public int getPreferenceCount() {
        return mChildren.size();
    }

    public Preference getPreference(int index) {
        return index < 0 || index >= mChildren.size() ? null
                : mChildren.get(index);
    }

    public Preference findPreference(CharSequence key) {
        if (key == null) {
            return null;
        }
        for (Preference preference : mChildren) {
            if (key.toString().equals(preference.getKey())) {
                return preference;
            }
            if (preference instanceof PreferenceGroup) {
                Preference found = ((PreferenceGroup) preference)
                        .findPreference(key);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    public List<Preference> children() {
        return mChildren;
    }
}
