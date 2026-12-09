package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Looper;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxSurface;
import tartine.gfx.testing.RecordingBackend;

/** Activity-scoped window services and decor-hosted application panels. */
class WindowManagerImplTest {
    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @Test
    void activityReturnsItsWindowsManager() {
        Activity activity = new Activity();

        final WindowManager manager = activity.getWindowManager();

        assertSame(manager, activity.getWindow().getWindowManager());
        assertSame(manager, activity.getSystemService(Context.WINDOW_SERVICE));
        assertSame(manager, activity.getSystemService(WindowManager.class));
        assertNotNull(manager.getDefaultDisplay());
    }

    @Test
    void windowMetricsCoverTheDesktopWindow() {
        WindowManager manager = new Activity().getWindowManager();

        WindowMetrics current = manager.getCurrentWindowMetrics();

        assertEquals(new Rect(0, 0, 480, 960), current.getBounds());
        assertEquals(1.0f, current.getDensity());
        assertNotNull(current.getWindowInsets());
        assertEquals(current.getBounds(), manager.getMaximumWindowMetrics().getBounds());
    }

    @Test
    void applicationPanelUsesWindowPositionAndDetaches() {
        Activity activity = new Activity();
        final WindowManager manager = activity.getWindowManager();
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        ViewRootImpl root = new ViewRootImpl(activity);
        root.setView(decor);
        View content = new View(activity);
        activity.setContentView(content);
        final View popup = new View(activity);
        WindowManager.LayoutParams params = new WindowManager.LayoutParams();
        params.width = 40;
        params.height = 50;
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 23;
        params.y = 31;
        params.setTitle("Popup");

        manager.addView(popup, params);
        layout(decor);

        assertEquals(2, decor.getChildCount());
        assertSame(popup, decor.getChildAt(1));
        assertEquals(23, popup.getLeft());
        assertEquals(31, popup.getTop());
        assertEquals(63, popup.getRight());
        assertEquals(81, popup.getBottom());
        assertEquals("Popup", params.getTitle());
        Rect visible = new Rect();
        popup.getWindowVisibleDisplayFrame(visible);
        assertEquals(new Rect(0, 0, 480, 960), visible);
        popup.setSystemGestureExclusionRects(List.of(new Rect(1, 2, 3, 4)));
        assertEquals(List.of(new Rect(1, 2, 3, 4)),
                popup.getSystemGestureExclusionRects());

        params.x = 47;
        params.y = 59;
        manager.updateViewLayout(popup, params);
        layout(decor);

        assertEquals(47, popup.getLeft());
        assertEquals(59, popup.getTop());

        manager.removeViewImmediate(popup);
        assertEquals(1, decor.getChildCount());
        assertSame(content, decor.getChildAt(0));
    }

    @Test
    void dimmedPanelPaintsItsScrimInsideTheSharedDecor() {
        GfxBackend.uninstall();
        RecordingBackend backend = new RecordingBackend();
        GfxBackend.install(backend);
        try {
            Activity activity = new Activity();
            activity.setContentView(new View(activity));
            View panel = new View(activity);
            WindowManager.LayoutParams params = new WindowManager.LayoutParams();
            params.flags = WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            params.dimAmount = 0.5f;
            activity.getWindowManager().addView(panel, params);
            DecorView decor = (DecorView) activity.getWindow().getDecorView();
            layout(decor);

            try (GfxSurface surface = backend.createSurface(480, 960)) {
                decor.dispatchDraw(Canvas.tartineCreate(surface.getCanvas()));
            }

            assertTrue(backend.calls.contains("drawColor(0x80000000)"),
                    () -> "missing dialog scrim in " + backend.calls);
        } finally {
            GfxBackend.uninstall();
        }
    }

    private static void layout(ViewGroup decor) {
        int width = View.MeasureSpec.makeMeasureSpec(480,
                View.MeasureSpec.MODE_EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(960,
                View.MeasureSpec.MODE_EXACTLY);
        decor.measure(width, height);
        decor.layout(0, 0, 480, 960);
    }
}
