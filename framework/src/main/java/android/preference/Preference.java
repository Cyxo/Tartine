package android.preference;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Tartine: the legacy preference model. A preference owns its title,
 * summary, key and default value; subclasses supply the row view and click
 * behavior. Persistence uses the same package SharedPreferences file as AOSP.
 */
public class Preference {

    public interface OnPreferenceChangeListener {
        boolean onPreferenceChange(Preference preference, Object newValue);
    }

    public interface OnPreferenceClickListener {
        boolean onPreferenceClick(Preference preference);
    }

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";
    private static final int ATTR_TITLE = 0x010101e1;
    private static final int ATTR_SUMMARY = 0x010101e9;
    private static final int ATTR_KEY = 0x010101e8;
    private static final int ATTR_DEFAULT_VALUE = 0x010101ed;
    private static final int ATTR_ENABLED = 0x0101003e;

    protected final Context mContext;
    protected final AttributeSet mAttrs;
    private String mKey;
    private CharSequence mTitle;
    private CharSequence mSummary;
    private Object mDefaultValue;
    private boolean mEnabled = true;
    private OnPreferenceChangeListener mOnPreferenceChangeListener;
    private OnPreferenceClickListener mOnPreferenceClickListener;
    private PreferenceManager mPreferenceManager;

    public Preference(Context context, AttributeSet attrs) {
        mContext = context;
        mAttrs = attrs;
        readAttributes();
    }

    private void readAttributes() {
        if (mAttrs == null) {
            return;
        }
        TypedArray a = mContext.obtainStyledAttributes(mAttrs,
                new int[] {ATTR_TITLE, ATTR_SUMMARY, ATTR_KEY,
                        ATTR_DEFAULT_VALUE, ATTR_ENABLED});
        try {
            mTitle = a.getText(0);
            mSummary = a.getText(1);
            mKey = a.getString(2);
            mEnabled = a.getBoolean(4, true);
            int defaultRes = a.getResourceId(3, 0);
            if (defaultRes != 0) {
                try {
                    mDefaultValue = mContext.getResources().getInteger(
                            defaultRes);
                } catch (RuntimeException ignored) {
                    mDefaultValue = a.getString(3);
                }
            }
        } finally {
            a.recycle();
        }
        if (mDefaultValue == null && mAttrs != null) {
            int index = -1;
            for (int i = 0; i < mAttrs.getAttributeCount(); i++) {
                if ("defaultValue".equals(mAttrs.getAttributeName(i))) {
                    index = i;
                    break;
                }
            }
            if (index >= 0) {
                mDefaultValue = mAttrs.getAttributeValue(index);
            }
        }
    }

    public Context getContext() {
        return mContext;
    }

    public String getKey() {
        return mKey;
    }

    public void setKey(String key) {
        mKey = key;
    }

    public CharSequence getTitle() {
        return mTitle;
    }

    public void setTitle(CharSequence title) {
        mTitle = title;
        notifyChanged();
    }

    public void setTitle(int titleResId) {
        setTitle(mContext.getText(titleResId));
    }

    public CharSequence getSummary() {
        return mSummary;
    }

    public void setSummary(CharSequence summary) {
        mSummary = summary;
        notifyChanged();
    }

    public void setSummary(int summaryResId) {
        setSummary(mContext.getText(summaryResId));
    }

    public void setDefaultValue(Object defaultValue) {
        mDefaultValue = defaultValue;
    }

    public boolean isEnabled() {
        return mEnabled;
    }

    public void setEnabled(boolean enabled) {
        mEnabled = enabled;
        notifyChanged();
    }

    public void setOnPreferenceChangeListener(
            OnPreferenceChangeListener listener) {
        mOnPreferenceChangeListener = listener;
    }

    public void setOnPreferenceClickListener(
            OnPreferenceClickListener listener) {
        mOnPreferenceClickListener = listener;
    }

    public boolean callChangeListener(Object newValue) {
        return mOnPreferenceChangeListener == null
                || mOnPreferenceChangeListener.onPreferenceChange(this,
                        newValue);
    }

    public boolean performClick() {
        if (!mEnabled) {
            return false;
        }
        if (mOnPreferenceClickListener != null) {
            return mOnPreferenceClickListener.onPreferenceClick(this);
        }
        return false;
    }

    public PreferenceManager getPreferenceManager() {
        return mPreferenceManager;
    }

    public void setPreferenceManager(PreferenceManager manager) {
        mPreferenceManager = manager;
    }

    public SharedPreferences getSharedPreferences() {
        return PreferenceManager.getDefaultSharedPreferences(mContext);
    }

    protected boolean shouldPersist() {
        return mKey != null;
    }

    public boolean persistString(String value) {
        if (!shouldPersist()) {
            return false;
        }
        return getSharedPreferences().edit().putString(mKey, value).commit();
    }

    public String getPersistedString(String defaultReturnValue) {
        return shouldPersist()
                ? getSharedPreferences().getString(mKey, defaultReturnValue)
                : defaultReturnValue;
    }

    public boolean persistBoolean(boolean value) {
        if (!shouldPersist()) {
            return false;
        }
        return getSharedPreferences().edit().putBoolean(mKey, value).commit();
    }

    public boolean getPersistedBoolean(boolean defaultReturnValue) {
        if (!shouldPersist()) {
            return defaultReturnValue;
        }
        boolean fallback = defaultReturnValue;
        if (mDefaultValue instanceof Boolean) {
            fallback = (Boolean) mDefaultValue;
        } else if (mDefaultValue instanceof String) {
            fallback = Boolean.parseBoolean((String) mDefaultValue);
        }
        return getSharedPreferences().getBoolean(mKey, fallback);
    }

    public boolean persistInt(int value) {
        if (!shouldPersist()) {
            return false;
        }
        return getSharedPreferences().edit().putInt(mKey, value).commit();
    }

    public int getPersistedInt(int defaultReturnValue) {
        if (!shouldPersist()) {
            return defaultReturnValue;
        }
        int fallback = defaultReturnValue;
        if (mDefaultValue instanceof Integer) {
            fallback = (Integer) mDefaultValue;
        } else if (mDefaultValue instanceof String) {
            try {
                fallback = Integer.parseInt((String) mDefaultValue);
            } catch (NumberFormatException ignored) {
            }
        }
        return getSharedPreferences().getInt(mKey, fallback);
    }

    public View getView(View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = createRow();
        }
        bind(view);
        return view;
    }

    protected View createRow() {
        LinearLayout row = new LinearLayout(mContext);
        row.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (12.0f * mContext.getResources()
                .getDisplayMetrics().density);
        row.setPadding(padding, padding, padding, padding);
        TextView title = new TextView(mContext);
        title.setTag("tartine-preference-title");
        row.addView(title);
        TextView summary = new TextView(mContext);
        summary.setTag("tartine-preference-summary");
        row.addView(summary);
        row.setOnClickListener(v -> performClick());
        return row;
    }

    protected void bind(View view) {
        TextView title = view.findViewWithTag("tartine-preference-title");
        TextView summary = view.findViewWithTag(
                "tartine-preference-summary");
        if (title != null) {
            title.setText(mTitle);
        }
        if (summary != null) {
            summary.setText(mSummary);
            summary.setVisibility(mSummary == null ? View.GONE
                    : View.VISIBLE);
        }
        view.setEnabled(mEnabled);
    }

    public void notifyChanged() {
    }
}
