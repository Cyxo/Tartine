package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.MenuInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.window.OnBackInvokedDispatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.PackageConfig;

/**
 * Activity-level seams the androidx appcompat layer drives during startup:
 * the options-menu inflater is lazily created and cached per activity, and
 * {@code runOnUiThread} routes work to the activity's UI thread.
 */
class ActivityTest {

    @BeforeEach
    void configureApp() {
        PackageConfig.install("com.example.activity", 36, 0);
    }

    @AfterEach
    void resetConfig() {
        PackageConfig.reset();
    }

    @Test
    void menuInflaterIsLazilyCreatedAndCached() {
        Activity activity = new Activity();

        MenuInflater first = activity.getMenuInflater();
        assertNotNull(first);

        assertSame(first, activity.getMenuInflater());
    }

    @Test
    void backKeyFinishesOnKeyUp() {
        Activity activity = new Activity();

        assertTrue(activity.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)));
        assertFalse(activity.isFinishing());
        assertTrue(activity.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)));

        assertTrue(activity.isFinishing());
    }

    @Test
    void deprecatedProgressCommandsAreAccepted() {
        Activity activity = new Activity();

        activity.setProgress(5_000);
        activity.setSecondaryProgress(2_500);
        activity.setProgressBarVisibility(true);
        activity.setProgressBarIndeterminate(true);
        activity.setProgressBarIndeterminateVisibility(false);
    }

    @Test
    void unhandledTouchFallsBackToOnTouchEvent() {
        AtomicInteger calls = new AtomicInteger();
        Activity activity = new Activity() {
            @Override
            public boolean onTouchEvent(MotionEvent event) {
                calls.incrementAndGet();
                return true;
            }
        };

        assertTrue(activity.dispatchTouchEvent(MotionEvent.obtain(0L, 0L,
                MotionEvent.ACTION_DOWN, 10f, 10f, 0)));
        assertEquals(1, calls.get());
    }

    @Test
    void touchHandledByTheDecorDoesNotReachOnTouchEvent() {
        AtomicInteger calls = new AtomicInteger();
        Activity activity = new Activity() {
            @Override
            public boolean onTouchEvent(MotionEvent event) {
                calls.incrementAndGet();
                return true;
            }
        };
        View child = new View(activity);
        child.setOnTouchListener((view, event) -> true);
        ((ViewGroup) activity.getWindow().getDecorView()).addView(child,
                new ViewGroup.LayoutParams(100, 100));
        child.layout(0, 0, 100, 100);

        assertTrue(activity.dispatchTouchEvent(MotionEvent.obtain(0L, 0L,
                MotionEvent.ACTION_DOWN, 10f, 10f, 0)));
        assertEquals(0, calls.get());
    }

    @Test
    void backKeyPrefersTheInvokedCallbackQueue() {
        Activity activity = new Activity();
        AtomicInteger calls = new AtomicInteger();
        activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, calls::incrementAndGet);

        activity.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
        activity.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));

        assertEquals(1, calls.get());
        assertFalse(activity.isFinishing());
    }

    @Test
    void backHandledOnKeyDownDoesNotFinishAnotherActivityOnStrayKeyUp() {
        Activity first = new Activity() {
            @Override
            public boolean onKeyDown(int keyCode, KeyEvent event) {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    finish();
                    return true;
                }
                return super.onKeyDown(keyCode, event);
            }
        };
        assertTrue(first.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)));
        assertTrue(first.isFinishing());

        Activity next = new Activity();
        next.dispatchKeyEvent(
                new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
        assertFalse(next.isFinishing());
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
    void titleAndIconForwardToTheWindow() {
        Activity activity = new Activity();

        activity.setTitle("Musical Pro");

        assertEquals("Musical Pro", activity.getTitle());
        assertEquals("Musical Pro", activity.getWindow().getTitle());
        ColorDrawable icon = new ColorDrawable(0xff123456);
        activity.setIcon(icon);
        assertSame(icon, activity.getIcon());
        assertSame(icon, activity.getWindow().getIcon());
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
