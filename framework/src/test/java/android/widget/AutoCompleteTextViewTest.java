package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.Context;
import org.junit.jupiter.api.Test;

/**
 * The reduced {@code AutoCompleteTextView}: it is an {@code EditText} (so
 * Material's {@code instanceof} branches resolve), carries the suggestion
 * threshold, and answers the popup-state surface without a dropdown window.
 */
class AutoCompleteTextViewTest {

    private final Context context = new Context();

    @Test
    void isAnEditTextWithNoPopupUntilTheDropdownIsPorted() {
        AutoCompleteTextView view = new AutoCompleteTextView(context);

        EditText editText = view;
        assertSame(view, editText);
        assertFalse(view.isPopupShowing());
        view.showDropDown();
        assertFalse(view.isPopupShowing());
        view.dismissDropDown();
        assertEquals("android.widget.AutoCompleteTextView",
                view.getAccessibilityClassName());
    }

    @Test
    void thresholdDefaultsToTwoAndNeverDropsBelowOne() {
        AutoCompleteTextView view = new AutoCompleteTextView(context);

        assertEquals(2, view.getThreshold());
        view.setThreshold(4);
        assertEquals(4, view.getThreshold());
        view.setThreshold(0);
        assertEquals(1, view.getThreshold());
    }

    @Test
    void dismissListenerIsRetainedForTheGuestSide() {
        AutoCompleteTextView view = new AutoCompleteTextView(context);
        AutoCompleteTextView.OnDismissListener listener = () -> { };

        view.setOnDismissListener(listener);

        assertSame(listener, view.getOnDismissListener());
    }
}