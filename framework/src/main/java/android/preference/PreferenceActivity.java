package android.preference;

import android.app.ListActivity;
import android.content.Context;
import android.content.res.XmlResourceParser;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import org.xmlpull.v1.XmlPullParser;

/**
 * Tartine: the legacy XML preference screen host. Unlike a device this is a
 * flat list of preference rows; categories are title rows and dialog
 * preferences open their own overlay.
 */
public class PreferenceActivity extends ListActivity {

    private final List<Preference> mPreferences = new ArrayList<>();
    private PreferenceManager mPreferenceManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mPreferenceManager = new PreferenceManager(this);
    }

    public PreferenceManager getPreferenceManager() {
        if (mPreferenceManager == null) {
            mPreferenceManager = new PreferenceManager(this);
        }
        return mPreferenceManager;
    }

    public void addPreferencesFromResource(int preferencesResId) {
        mPreferences.clear();
        XmlResourceParser parser = getResources().getXml(preferencesResId);
        try {
            int event = parser.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    Preference preference = createPreference(parser);
                    if (preference != null) {
                        getPreferenceManager().addPreference(preference);
                        mPreferences.add(preference);
                    }
                }
                event = parser.next();
            }
        } catch (Exception e) {
            throw new RuntimeException("Unable to load preferences: " + e, e);
        } finally {
            parser.close();
        }
        setListAdapter(new PreferenceAdapter());
    }

    private Preference createPreference(AttributeSet attrs) {
        // The parser is the AttributeSet for the current start tag.
        String name = ((XmlResourceParser) attrs).getName();
        try {
            if ("PreferenceCategory".equals(name)) {
                return new PreferenceCategory(this, attrs);
            }
            if ("CheckBoxPreference".equals(name)) {
                return new CheckBoxPreference(this, attrs);
            }
            if ("DialogPreference".equals(name)) {
                return new DialogPreference(this, attrs);
            }
            if ("PreferenceScreen".equals(name)) {
                Preference screen = new PreferenceCategory(this, attrs);
                return screen.getTitle() == null ? null : screen;
            }
            Class<?> type = Class.forName(name, true,
                    getClassLoader());
            if (!Preference.class.isAssignableFrom(type)) {
                return null;
            }
            Constructor<?> ctor = type.getConstructor(Context.class,
                    AttributeSet.class);
            return (Preference) ctor.newInstance(this, attrs);
        } catch (Exception e) {
            return null;
        }
    }

    private final class PreferenceAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return mPreferences.size();
        }

        @Override
        public Object getItem(int position) {
            return mPreferences.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            return mPreferences.get(position).getView(convertView, parent);
        }
    }
}
