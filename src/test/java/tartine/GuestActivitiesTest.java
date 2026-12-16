package tartine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.os.Looper;
import android.view.ViewRootImpl;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.ActivityTaskManager;
import tartine.fw.ActivityTaskManager.ActivityEntry;
import tartine.fw.PermissionManager;

/**
 * Host activity stack: lifecycle ordering, the shared ViewRootImpl across
 * same-app launches, finish/pop, and the empty-task window close.
 */
class GuestActivitiesTest {
    private static final String PKG = "com.example.app";
    private static final int THEME = 0x7f010002;

    private final List<String> events = new ArrayList<>();
    private GuestActivities activities;
    private ViewRootImpl root;
    private FirstActivity first;
    private int emptyCalls;

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @BeforeEach
    void launchTask() {
        RecordingActivity.recordTo(events);
        PermissionManager.configure(PKG, List.of(), 36, null);
        ActivityTaskManager.reset();
        ActivityTaskManager.configure(PKG, List.of(
                entry(FirstActivity.class, 0),
                entry(SecondActivity.class, THEME),
                entry(RedirectActivity.class, 0),
                entry(BrokenActivity.class, 0)), 0, 11);
        first = new FirstActivity();
        root = new ViewRootImpl(first);
        activities = new GuestActivities(getClass().getClassLoader(), root,
                () -> emptyCalls++);
        ActivityTaskManager.setHost(activities);
        activities.launchInitial(first, new Intent(Intent.ACTION_MAIN));
        events.clear();
    }

    @AfterEach
    void resetFramework() {
        ActivityTaskManager.reset();
        PermissionManager.reset();
        RecordingActivity.stopRecording();
    }

    private static ActivityEntry entry(Class<?> type, int theme) {
        return new ActivityEntry(type.getName(), type.getName(), theme,
                List.of());
    }

    @Test
    void attachRequestsTheManifestOrientationOfEachActivity() {
        List<Integer> requested = new ArrayList<>();
        FirstActivity fresh = new FirstActivity();
        GuestActivities launched = new GuestActivities(
                getClass().getClassLoader(), new ViewRootImpl(fresh),
                () -> emptyCalls++, requested::add);
        ActivityTaskManager.configure(PKG, List.of(
                new ActivityEntry(FirstActivity.class.getName(),
                        FirstActivity.class.getName(), 0,
                        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, List.of(),
                        null, 0),
                entry(SecondActivity.class, THEME)), 0, 36);
        ActivityTaskManager.setHost(launched);

        launched.launchInitial(fresh, new Intent(Intent.ACTION_MAIN));
        fresh.startActivity(new Intent(fresh, SecondActivity.class));

        assertEquals(List.of(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED), requested);
    }

    @Test
    void initialLaunchKeepsTheActivityReplacedDuringStart() {
        RedirectActivity redirect = new RedirectActivity();
        ViewRootImpl redirectRoot = new ViewRootImpl(redirect);
        GuestActivities launched = new GuestActivities(
                getClass().getClassLoader(), redirectRoot, () -> emptyCalls++);
        ActivityTaskManager.setHost(launched);

        launched.launchInitial(redirect, new Intent(Intent.ACTION_MAIN));

        assertTrue(redirect.isDestroyed());
        assertEquals(1, launched.depth());
        assertTrue(launched.current() instanceof SecondActivity);
        assertSame(launched.current().getWindow().getDecorView(),
                redirectRoot.getView());
    }

    @Test
    void nestedLaunchDoesNotReattachAnActivityFinishedDuringStart() {
        first.startActivity(new Intent(first, RedirectActivity.class));

        assertEquals(2, activities.depth());
        assertTrue(activities.current() instanceof SecondActivity);
        assertSame(activities.current().getWindow().getDecorView(),
                root.getView());
    }

    @Test
    void navigationRunsAfterTheCurrentMainCallbackReturns() {
        Looper main = Looper.getMainLooper();
        main.setDriverPumped(true);
        try {
            first.startActivity(new Intent(first, SecondActivity.class));

            assertEquals(1, activities.depth(),
                    "the launch is a main-queue message, not inline teardown");
            assertSame(first, activities.current());
            assertTrue(events.isEmpty(),
                    "the caller remains untouched during its callback");

            drainMainQueue();
            assertEquals(2, activities.depth());
            Activity second = activities.current();
            assertTrue(second instanceof SecondActivity);
            events.clear();

            second.finish();
            assertSame(second, activities.current(),
                    "finish also waits for the callback boundary");

            drainMainQueue();
            assertEquals(1, activities.depth());
            assertSame(first, activities.current());
        } finally {
            drainMainQueue();
            main.setDriverPumped(false);
        }
    }

    private static void drainMainQueue() {
        Runnable action;
        while ((action = Looper.getMainLooper().getQueue().poll()) != null) {
            action.run();
        }
    }

    @Test
    void launchPausesTheTopAndSwapsTheDecorOnTheSameRoot() {
        first.startActivity(new Intent(first, SecondActivity.class));

        assertEquals(List.of("FirstActivity.onPause",
                "SecondActivity.onCreate", "SecondActivity.onStart",
                "SecondActivity.onResume", "FirstActivity.onStop"), events);
        assertEquals(2, activities.depth());
        Activity second = activities.current();
        assertSame(second.getWindow().getDecorView(), root.getView(),
                "the same ViewRootImpl now hosts the new activity's decor");
    }

    @Test
    void secondActivitySeesItsOwnThemeIntentAndDecor() {
        first.startActivity(new Intent(first, SecondActivity.class)
                .putExtra("count", 7));
        SecondActivity second = (SecondActivity) activities.current();

        assertEquals(THEME, second.getThemeResId());
        assertEquals(7, second.getIntent().getIntExtra("count", 0));
        assertSame(second.getWindow().getDecorView(), root.getView(),
                "the new activity's decor is attached to the shared root");
        assertTrue(second.getWindow().getDecorView().isAttachedToWindow());
        assertFalse(first.getWindow().getDecorView().isAttachedToWindow(),
                "the previous decor was detached");
    }

    @Test
    void recreateRelaunchesTheTopWithItsStateAndLaunchIdentity() {
        first.setTheme(THEME);
        Intent intent = new Intent(Intent.ACTION_VIEW).putExtra("count", 11);
        first.setIntent(intent);

        first.recreate();

        Activity replacement = activities.current();
        assertNotSame(first, replacement);
        assertTrue(replacement instanceof FirstActivity);
        assertTrue(first.isDestroyed());
        assertTrue(first.isChangingConfigurations());
        assertEquals(THEME, replacement.getThemeResId());
        assertSame(intent, replacement.getIntent());
        assertEquals(1, activities.depth());
        assertSame(replacement.getWindow().getDecorView(), root.getView());
        assertEquals(List.of("FirstActivity.onPause",
                "FirstActivity.onSaveInstanceState",
                "FirstActivity.onStop", "FirstActivity.onDestroy",
                "FirstActivity.onCreate:restored", "FirstActivity.onStart",
                "FirstActivity.onResume"), events);
    }

    @Test
    void startForResultDeliversTheChildResultBeforeResumingTheCaller() {
        first.startActivityForResult(
                new Intent(first, SecondActivity.class), 7);
        SecondActivity second = (SecondActivity) activities.current();
        events.clear();

        second.setResult(Activity.RESULT_OK,
                new Intent().putExtra("v", "payload"));
        second.finish();

        assertEquals(List.of("SecondActivity.onPause", "SecondActivity.onStop",
                "SecondActivity.onDestroy",
                "FirstActivity.onActivityResult:7:-1:payload",
                "FirstActivity.onStart", "FirstActivity.onResume"), events);
        assertSame(first, activities.current());
    }

    @Test
    void startForResultWithoutSetResultDeliversCanceled() {
        first.startActivityForResult(
                new Intent(first, SecondActivity.class), 9);
        SecondActivity second = (SecondActivity) activities.current();
        events.clear();

        second.finish();

        assertTrue(events.contains(
                "FirstActivity.onActivityResult:9:0:null"), events.toString());
    }

    @Test
    void finishPopsAndResumesThePreviousActivity() {
        first.startActivity(new Intent(first, SecondActivity.class));
        SecondActivity second = (SecondActivity) activities.current();
        events.clear();

        second.finish();

        assertEquals(List.of("SecondActivity.onPause", "SecondActivity.onStop",
                "SecondActivity.onDestroy", "FirstActivity.onStart", "FirstActivity.onResume"),
                events);
        assertEquals(1, activities.depth());
        assertSame(first, activities.current());
        assertSame(first.getWindow().getDecorView(), root.getView());
        assertEquals(0, emptyCalls);
    }

    @Test
    void finishingTheLastActivityClosesTheTask() {
        first.finish();

        assertEquals(List.of("FirstActivity.onPause", "FirstActivity.onStop",
                "FirstActivity.onDestroy"), events);
        assertEquals(0, activities.depth());
        assertEquals(1, emptyCalls);
    }

    @Test
    void finishingBackgroundActivityLeavesTheTopAlone() {
        first.startActivity(new Intent(first, SecondActivity.class));
        final SecondActivity second = (SecondActivity) activities.current();
        events.clear();

        first.finish();

        assertEquals(List.of("FirstActivity.onStop", "FirstActivity.onDestroy"), events);
        assertSame(second, activities.current());
        assertSame(second.getWindow().getDecorView(), root.getView());
        assertEquals(0, emptyCalls);
    }

    @Test
    void failedLaunchKeepsThePreviousActivityOnScreen() {
        first.startActivity(new Intent(first, BrokenActivity.class));

        assertEquals(1, activities.depth());
        assertSame(first, activities.current());
        assertSame(first.getWindow().getDecorView(), root.getView());
        assertTrue(events.contains("FirstActivity.onResume"),
                "the predecessor is resumed again: " + events);
        assertEquals(0, emptyCalls);
    }

    @Test
    void closeAllDestroysEveryRemainingActivity() {
        first.startActivity(new Intent(first, SecondActivity.class));
        events.clear();

        activities.closeAll();

        assertEquals(List.of("SecondActivity.onPause", "SecondActivity.onStop",
                "SecondActivity.onDestroy", "FirstActivity.onPause", "FirstActivity.onStop",
                "FirstActivity.onDestroy"), events);
        assertEquals(0, activities.depth());
    }

    /** Lifecycle recorder shared by the stand-in activities. */
    public abstract static class RecordingActivity extends Activity {
        private static List<String> log;

        static void recordTo(List<String> events) {
            log = events;
        }

        static void stopRecording() {
            log = null;
        }

        private void record(String callback) {
            if (log != null) {
                log.add(getClass().getSimpleName() + "." + callback);
            }
        }

        @Override
        protected void onCreate(Bundle state) {
            super.onCreate(state);
            record(state == null ? "onCreate" : "onCreate:restored");
        }

        @Override
        protected void onSaveInstanceState(Bundle state) {
            record("onSaveInstanceState");
            state.putString("marker", "saved");
            super.onSaveInstanceState(state);
        }

        @Override
        protected void onStart() {
            super.onStart();
            record("onStart");
        }

        @Override
        protected void onResume() {
            super.onResume();
            record("onResume");
        }

        @Override
        protected void onPause() {
            record("onPause");
            super.onPause();
        }

        @Override
        protected void onStop() {
            record("onStop");
            super.onStop();
        }

        @Override
        protected void onDestroy() {
            record("onDestroy");
            super.onDestroy();
        }

        @Override
        protected void onActivityResult(int requestCode, int resultCode,
                Intent data) {
            record("onActivityResult:" + requestCode + ":" + resultCode + ":"
                    + (data == null ? "null" : data.getStringExtra("v")));
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    public static final class FirstActivity extends RecordingActivity {
    }

    public static final class SecondActivity extends RecordingActivity {
    }

    /** Replaces itself during onStart, as a persisted startup redirect does. */
    public static final class RedirectActivity extends RecordingActivity {
        @Override
        protected void onStart() {
            super.onStart();
            startActivity(new Intent(this, SecondActivity.class));
            finish();
        }
    }

    /** A launch whose onCreate fails, as a guest gap would. */
    public static final class BrokenActivity extends RecordingActivity {
        @Override
        protected void onCreate(Bundle state) {
            super.onCreate(state);
            throw new UnsupportedOperationException("guest gap");
        }
    }
}
