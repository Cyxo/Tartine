package android.preference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.view.View;
import org.junit.jupiter.api.Test;

class PreferenceTest {

    @Test
    void persistedValuesUseDefaultsAndTheAppStore() {
        Context context = new Context();
        Preference preference = new Preference(context, null);
        preference.setKey("answer-" + System.nanoTime());
        preference.setDefaultValue(4);

        assertEquals(4, preference.getPersistedInt(0));
        assertTrue(preference.persistInt(9));
        assertEquals(9, preference.getPersistedInt(0));
    }

    @Test
    void checkboxPreferencePersistsItsCheckedState() {
        Context context = new Context();
        CheckBoxPreference preference = new CheckBoxPreference(context, null);
        String key = "enabled-" + System.nanoTime();
        preference.setKey(key);

        preference.setChecked(true);

        assertTrue(preference.isChecked());
        assertTrue(PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean(key, false));
    }

    @Test
    void dialogPreferenceBuildsItsOverlay() {
        DialogPreference preference = new DialogPreference(new Context(), null);
        preference.setKey("dialog-" + System.nanoTime());
        preference.setDialogTitle("White Keys per Screen");

        preference.showDialog(null);

        assertTrue(preference.getDialog() != null);
        preference.getDialog().dismiss();
    }

    @Test
    void dialogPreferenceRowClickOpensItsDialog() {
        DialogPreference preference = new DialogPreference(new Context(), null);
        preference.setKey("row-dialog-" + System.nanoTime());
        preference.setDialogTitle("White Keys per Screen");
        View row = preference.getView(null, null);

        row.performClick();

        assertTrue(preference.getDialog() != null);
        preference.getDialog().dismiss();
    }

    @Test
    void screenFindsNestedPreferences() {
        Context context = new Context();
        PreferenceScreen screen = new PreferenceScreen(context, null);
        PreferenceCategory category = new PreferenceCategory(context, null);
        CheckBoxPreference child = new CheckBoxPreference(context, null);
        String key = "nested-" + System.nanoTime();
        child.setKey(key);
        category.addPreference(child);
        screen.addPreference(category);

        assertSame(child, screen.findPreference(key));
    }
}
