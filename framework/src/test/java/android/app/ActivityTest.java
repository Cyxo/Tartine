package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.Intent;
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
    void resultsDefaultToCanceledAndRoundTripThroughTheCallback() {
        List<String> received = new ArrayList<>();
        Activity activity = new Activity() {
            @Override
            protected void onActivityResult(int requestCode, int resultCode,
                    Intent data) {
                received.add(requestCode + ":" + resultCode + ":"
                        + (data == null ? "null" : data.getStringExtra("v")));
            }
        };
        assertEquals(Activity.RESULT_CANCELED, activity.getResultCode());
        assertNull(activity.getResultData());

        Intent data = new Intent().putExtra("v", "payload");
        activity.setResult(Activity.RESULT_OK, data);
        assertEquals(Activity.RESULT_OK, activity.getResultCode());
        assertSame(data, activity.getResultData());

        // Delivery goes through the virtual callback ComponentActivity
        // overrides to flush its ActivityResultRegistry.
        activity.performActivityResult(7, Activity.RESULT_OK, data);
        assertEquals(List.of("7:-1:payload"), received);
    }

    @Test
    void startActivityForResultWithoutHostRemainsNoOp() {
        Activity activity = new Activity();
        activity.startActivityForResult(new Intent("missing.action"), 3);
        // The manager has no app configured in this framework test; the call
        // is logged and ignored rather than reaching the host runtime.
        assertEquals(Activity.RESULT_CANCELED, activity.getResultCode());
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
