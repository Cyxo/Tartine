package tartine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.app.Activity;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** AOSP window feature requests and the dialog focus delegation. */
class WindowFeatureTest {

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @Test
    void featureRequestsAreRecordedAndReported() {
        Activity activity = new Activity();
        Window window = activity.getWindow();
        assertFalse(window.hasFeature(Window.FEATURE_NO_TITLE));
        assertEquals(0, window.getFeatures());

        assertTrue(window.requestFeature(Window.FEATURE_NO_TITLE));
        assertTrue(window.hasFeature(Window.FEATURE_NO_TITLE));
        assertEquals(1 << Window.FEATURE_NO_TITLE, window.getFeatures());

        assertTrue(window.requestFeature(Window.FEATURE_INDETERMINATE_PROGRESS));
        assertTrue(window.hasFeature(Window.FEATURE_NO_TITLE));
        assertTrue(window.hasFeature(Window.FEATURE_INDETERMINATE_PROGRESS));
        assertFalse(window.hasFeature(Window.FEATURE_ACTION_BAR));

        // Out-of-range ids are refused instead of corrupting the mask.
        assertFalse(window.requestFeature(-1));
        assertFalse(window.requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS + 1));
    }

    @Test
    void windowAnimationsAreStoredOnTheAttributes() {
        Activity activity = new Activity();
        Window window = activity.getWindow();
        assertEquals(0, window.getAttributes().windowAnimations);
        window.setWindowAnimations(0x7f010003);
        assertEquals(0x7f010003, window.getAttributes().windowAnimations);
    }

    @Test
    void dialogFocusComesFromItsOwnWindow() {
        Activity activity = new Activity();
        android.app.Dialog dialog = new android.app.Dialog(activity);
        assertTrue(dialog.requestWindowFeature(Window.FEATURE_NO_TITLE));
        assertTrue(dialog.getWindow().hasFeature(Window.FEATURE_NO_TITLE));
        assertNull(dialog.getCurrentFocus());

        View content = new View(activity);
        content.setFocusable(true);
        dialog.setContentView(content);
        assertTrue(content.requestFocus());
        assertSame(content, dialog.getCurrentFocus());
    }
}
