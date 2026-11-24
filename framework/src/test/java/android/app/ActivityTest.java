package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.os.Looper;
import android.view.MenuInflater;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * Activity-level seams the androidx appcompat layer drives during startup:
 * the options-menu inflater is lazily created and cached per activity, and
 * {@code runOnUiThread} routes work to the activity's UI thread.
 */
class ActivityTest {

    @Test
    void menuInflaterIsLazilyCreatedAndCached() {
        Activity activity = new Activity();

        MenuInflater first = activity.getMenuInflater();
        assertNotNull(first);

        assertSame(first, activity.getMenuInflater());
    }

    @Test
    void runOnUiThreadRunsInlineOnTheUiThread() {
        Activity activity = new Activity();
        List<String> ran = new ArrayList<>();

        activity.runOnUiThread(() -> ran.add(Thread.currentThread().getName()));

        assertEquals(List.of(Thread.currentThread().getName()), ran,
                "an on-thread caller runs the action inline");
    }

    @Test
    void runOnUiThreadPostsAnOffThreadActionThroughTheUiLooper()
            throws Exception {
        AtomicReference<Activity> activity = new AtomicReference<>();
        Thread uiThread = new Thread(() -> {
            Looper.prepare();
            activity.set(new Activity());
        }, "fake-ui");
        uiThread.start();
        uiThread.join();

        List<String> ran = new ArrayList<>();
        activity.get().runOnUiThread(
                () -> ran.add(Thread.currentThread().getName()));

        assertEquals(1, ran.size(), "the off-thread action was delivered");
        assertNotEquals("fake-ui", ran.get(0),
                "an off-thread caller is posted, not run on the UI thread");
    }
}
