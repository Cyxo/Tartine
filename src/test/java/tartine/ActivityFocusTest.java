package tartine;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.app.Activity;
import android.os.Looper;
import android.view.View;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** AOSP {@code Activity}/{@code Window.getCurrentFocus} decor delegation. */
class ActivityFocusTest {

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @Test
    void currentFocusFollowsTheDecorFocus() {
        Activity activity = new Activity();
        // No window attached yet: AOSP answers null rather than creating one.
        assertNull(activity.getCurrentFocus());

        View content = new View(activity);
        activity.setContentView(content);
        assertNull(activity.getCurrentFocus());
        assertNull(activity.getWindow().getCurrentFocus());

        // A plain View is not focusable by default (AOSP View), so opt in.
        content.setFocusable(true);
        assertTrue(content.requestFocus());
        assertSame(content, activity.getCurrentFocus());
        assertSame(content, activity.getWindow().getCurrentFocus());

        content.clearFocus();
        assertNull(activity.getCurrentFocus());
    }
}
