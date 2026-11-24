package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/**
 * The gesture legs of the ported {@code HorizontalScrollView}: a drag past
 * the touch slop scrolls and cancels the child's click, a small drag still
 * clicks, the mouse wheel scrolls by the scroll factor, and a fling advances
 * through {@code computeScroll} until it settles inside the content range.
 */
class HorizontalScrollViewTest {

    private static final int VIEWPORT = 200;
    private static final int CONTENT_RANGE = 400;

    private final Context context = new Context();

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        GfxBackend.install(new RecordingBackend());
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    /** A 200px viewport over six clickable 100px children (range 400). */
    private HorizontalScrollView scrollViewWithButtons(AtomicInteger clicks) {
        HorizontalScrollView scroll = new HorizontalScrollView(context);
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 6; i++) {
            Button button = new Button(context);
            button.setClickable(true);
            button.setOnClickListener(view -> clicks.incrementAndGet());
            row.addView(button, new LinearLayout.LayoutParams(100, 50));
        }
        scroll.addView(row, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, 50));
        scroll.measure(exactly(VIEWPORT), exactly(50));
        scroll.layout(0, 0, VIEWPORT, 50);
        return scroll;
    }

    private static int exactly(int size) {
        return View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY);
    }

    private static MotionEvent event(long time, int action, float x) {
        return MotionEvent.obtain(0L, time, action, x, 25f, 0);
    }

    private static MotionEvent wheel(float hscroll, float vscroll, int meta) {
        MotionEvent.PointerProperties properties =
                new MotionEvent.PointerProperties();
        properties.id = 0;
        properties.toolType = MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords coords = new MotionEvent.PointerCoords();
        coords.x = 150;
        coords.y = 25;
        coords.setAxisValue(MotionEvent.AXIS_HSCROLL, hscroll);
        coords.setAxisValue(MotionEvent.AXIS_VSCROLL, vscroll);
        return MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_SCROLL, 1,
                new MotionEvent.PointerProperties[] {properties},
                new MotionEvent.PointerCoords[] {coords}, meta, 0,
                1.0f, 1.0f, 0, 0, InputDevice.SOURCE_MOUSE, 0);
    }

    @Test
    void dragPastSlopScrollsInsteadOfClicking() {
        AtomicInteger clicks = new AtomicInteger();
        HorizontalScrollView scroll = scrollViewWithButtons(clicks);

        // One-second steps keep the release velocity below the fling minimum.
        scroll.dispatchTouchEvent(event(0, MotionEvent.ACTION_DOWN, 150));
        scroll.dispatchTouchEvent(event(1000, MotionEvent.ACTION_MOVE, 100));
        scroll.dispatchTouchEvent(event(2000, MotionEvent.ACTION_MOVE, 60));
        scroll.dispatchTouchEvent(event(3000, MotionEvent.ACTION_UP, 60));

        assertEquals(40, scroll.getScrollX(),
                "the second move follows the pointer (the slop is not scrolled)");
        assertEquals(0, clicks.get(), "interception cancels the child's click");
    }

    @Test
    void smallDragStillClicksTheChild() {
        AtomicInteger clicks = new AtomicInteger();
        HorizontalScrollView scroll = scrollViewWithButtons(clicks);

        scroll.dispatchTouchEvent(event(0, MotionEvent.ACTION_DOWN, 150));
        scroll.dispatchTouchEvent(event(16, MotionEvent.ACTION_MOVE, 148));
        scroll.dispatchTouchEvent(event(32, MotionEvent.ACTION_UP, 148));

        assertEquals(1, clicks.get());
        assertEquals(0, scroll.getScrollX());
    }

    @Test
    void wheelScrollsByTheScrollFactor() {
        HorizontalScrollView scroll = scrollViewWithButtons(new AtomicInteger());
        float factor = ViewConfiguration.get(context)
                .getScaledHorizontalScrollFactor();

        scroll.dispatchGenericMotionEvent(wheel(1f, 0f, 0));
        assertEquals(Math.round(factor), scroll.getScrollX());

        scroll.dispatchGenericMotionEvent(wheel(-100f, 0f, 0));
        assertEquals(0, scroll.getScrollX(), "clamped at the content start");

        scroll.dispatchGenericMotionEvent(
                wheel(0f, -1f, KeyEvent.META_SHIFT_ON));
        assertEquals(Math.round(factor), scroll.getScrollX(),
                "shift + vertical wheel is horizontal scrolling");
    }

    @Test
    void flingAdvancesAndSettlesInsideTheRange() {
        HorizontalScrollView scroll = scrollViewWithButtons(new AtomicInteger());

        scroll.fling(2000);

        int settled = -1;
        int stableFrames = 0;
        long deadline = SystemClock.uptimeMillis() + 4000;
        while (SystemClock.uptimeMillis() < deadline && stableFrames < 10) {
            scroll.computeScroll();
            if (scroll.getScrollX() == settled) {
                stableFrames++;
            } else {
                stableFrames = 0;
                settled = scroll.getScrollX();
            }
            SystemClock.sleep(16);
        }

        assertTrue(settled > 0, "the fling moves the content");
        assertTrue(settled <= CONTENT_RANGE,
                "and never scrolls past the content range");
        assertTrue(stableFrames >= 10, "the fling finishes");
    }
}
