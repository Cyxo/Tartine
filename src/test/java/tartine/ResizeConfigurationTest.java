package tartine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.app.Activity;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewRootImpl;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.DisplayConfig;
import tartine.gfx.GfxBackend;
import tartine.gfx.skija.SkijaBackend;
import tartine.graphics.GuestSurface;

/** Host resize: live resources, configuration callbacks and traversal. */
class ResizeConfigurationTest {

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @BeforeEach
    void installRenderer() {
        DisplayConfig.reset();
        GfxBackend.uninstall();
        GfxBackend.install(new SkijaBackend());
    }

    @AfterEach
    void resetRenderer() {
        DisplayConfig.reset();
        GfxBackend.uninstall();
    }

    @Test
    void resizeRefreshesResourcesAndNotifiesActivityAndViewTree() {
        RecordingActivity activity = new RecordingActivity();
        LinearLayout decor = new LinearLayout(activity);
        RecordingView first = new RecordingView(activity);
        RecordingView second = new RecordingView(activity);
        decor.addView(first);
        decor.addView(second);
        ViewRootImpl root = new ViewRootImpl(activity);
        root.setView(decor);
        Resources resources = activity.getResources();
        Configuration configuration = resources.getConfiguration();
        DisplayMetrics metrics = resources.getDisplayMetrics();
        assertEquals(Configuration.ORIENTATION_PORTRAIT,
                configuration.orientation);

        try (GuestSurface target = new GuestSurface(480, 960)) {
            assertTrue(Main.resizeGuest(activity, target, root, 960, 480));

            assertSame(configuration, resources.getConfiguration());
            assertSame(metrics, resources.getDisplayMetrics());
            assertEquals(Configuration.ORIENTATION_LANDSCAPE,
                    configuration.orientation);
            assertEquals(960, configuration.screenWidthDp);
            assertEquals(480, configuration.screenHeightDp);
            assertEquals(960, metrics.widthPixels);
            assertEquals(480, metrics.heightPixels);
            assertEquals(List.of(Configuration.ORIENTATION_LANDSCAPE),
                    activity.orientations);
            assertEquals(List.of(Configuration.ORIENTATION_LANDSCAPE),
                    first.orientations);
            assertEquals(List.of(Configuration.ORIENTATION_LANDSCAPE),
                    second.orientations);
            assertTrue(root.tartineNeedsTraversal());

            assertFalse(Main.resizeGuest(activity, target, root, 960, 480));
            assertEquals(1, activity.orientations.size());
            assertEquals(1, first.orientations.size());

            assertTrue(Main.resizeGuest(activity, target, root, 480, 960));
            assertEquals(Configuration.ORIENTATION_PORTRAIT,
                    configuration.orientation);
            assertEquals(List.of(Configuration.ORIENTATION_LANDSCAPE,
                    Configuration.ORIENTATION_PORTRAIT), activity.orientations);
            assertEquals(2, first.orientations.size());
            assertEquals(2, second.orientations.size());
        }
    }

    private static final class RecordingActivity extends Activity {
        private final List<Integer> orientations = new ArrayList<>();

        @Override
        public void onConfigurationChanged(Configuration configuration) {
            super.onConfigurationChanged(configuration);
            orientations.add(configuration.orientation);
        }
    }

    private static final class RecordingView extends View {
        private final List<Integer> orientations = new ArrayList<>();

        RecordingView(Activity activity) {
            super(activity);
        }

        @Override
        protected void onConfigurationChanged(Configuration configuration) {
            super.onConfigurationChanged(configuration);
            orientations.add(configuration.orientation);
        }
    }
}
