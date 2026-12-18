package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Canvas;
import android.os.Looper;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Window-root pins: the attach/detach handshake, focus fan-out and the input
 * entry points that the desktop host drives each frame (ADR-0014).
 */
class ViewRootImplTest {

    /**
     * The window root owns a main-thread handler, as on a device. The test
     * JVM starts without the guest looper {@code Main} prepares, so prepare
     * the process main looper once for this class.
     */
    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    /** Counts the tree-side callbacks a real attach must fire. */
    private static class RecordingView extends View {
        int attached;
        int detached;
        int focusChanges;
        boolean lastFocus;
        int downs;
        int keys;
        int draws;

        RecordingView() {
            super(null);
        }

        @Override
        protected void onAttachedToWindow() {
            attached++;
        }

        @Override
        protected void onDetachedFromWindow() {
            detached++;
        }

        @Override
        public void onWindowFocusChanged(boolean hasFocus) {
            focusChanges++;
            lastFocus = hasFocus;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                downs++;
                return true;
            }
            return true;
        }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            keys++;
            return true;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec,
                int heightMeasureSpec) {
            setMeasuredDimension(
                    MeasureSpec.getSize(widthMeasureSpec),
                    MeasureSpec.getSize(heightMeasureSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            draws++;
        }
    }

    /**
     * Compose's {@code AndroidComposeView} overrides {@code
     * dispatchHoverEvent} and reads the animation clock from it; mirror that
     * shape so a missing framework symbol fails this test instead of the
     * first real hover. The action list pins AOSP's hover hand-off: entering
     * on a MOVE synthesizes HOVER_ENTER before delivering the MOVE.
     */
    private static final class HoverView extends RecordingView {
        final List<Integer> hoverActions = new ArrayList<>();

        @Override
        protected boolean dispatchHoverEvent(MotionEvent event) {
            AnimationUtils.currentAnimationTimeMillis();
            hoverActions.add(event.getAction());
            return true;
        }
    }

    @Test
    void setViewAttachesTheWholeTreeAndDieDetachesIt() {
        ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        RecordingView child = new RecordingView();
        decor.addView(child);

        root.setView(decor);

        assertEquals(1, decor.getWindowAttachCount());
        assertEquals(1, child.getWindowAttachCount());
        assertSame(root, decor.getParent());
        assertTrue(child.isAttachedToWindow());
        assertTrue(root.isLayoutRequested());

        root.die(false);

        assertEquals(1, child.detached);
        assertNull(decor.getParent());
        assertFalse(decor.isAttachedToWindow());
        assertFalse(child.isAttachedToWindow());
    }

    /**
     * androidx's {@code GapWorker} reads {@code View.getWindowVisibility()}
     * before prefetching a scrolling RecyclerView. An attached view reports
     * the window root's visibility; an unattached view reports GONE.
     */
    @Test
    void attachedViewsReportWindowVisibility() {
        View unattached = new View(null);
        assertEquals(View.GONE, unattached.getWindowVisibility());

        ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        RecordingView child = new RecordingView();
        decor.addView(child);

        root.setView(decor);

        assertEquals(View.VISIBLE, decor.getWindowVisibility());
        assertEquals(View.VISIBLE, child.getWindowVisibility());

        root.die(false);
        assertEquals(View.GONE, child.getWindowVisibility());
    }

    /**
     * androidx reads {@code View.getDisplay()} during attach (ViewCompat's
     * RecyclerView refresh-rate probe). The window root owns the shell's one
     * display, every attached view reports it, and an unattached view has
     * none.
     */
    @Test
    void attachedViewsReportTheWindowDisplay() {
        View unattached = new View(null);
        assertNull(unattached.getDisplay());

        ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        RecordingView child = new RecordingView();
        decor.addView(child);

        root.setView(decor);

        Display display = decor.getDisplay();
        assertNotNull(display);
        assertSame(display, child.getDisplay());
        assertEquals(60.0f, display.getRefreshRate());
        assertEquals(480, display.getWidth());
        assertEquals(960, display.getHeight());

        root.die(false);
        assertNull(child.getDisplay());
        assertNull(decor.getDisplay());
    }

    @Test
    void windowFocusReachesTheTreeAndTheObserver() {
        ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        RecordingView child = new RecordingView();
        decor.addView(child);
        root.setView(decor);
        boolean[] observerFocus = new boolean[1];
        root.getViewTreeObserver().addOnWindowFocusChangeListener(
                hasFocus -> observerFocus[0] = hasFocus);

        root.windowFocusChanged(true);

        assertEquals(1, child.focusChanges);
        assertTrue(child.lastFocus);
        assertTrue(observerFocus[0]);
        assertTrue(root.hasWindowFocus());
    }

    @Test
    void globalLayoutRequestIsNotBlockedByMeasureTimeRequest() {
        final ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        FrameLayout input = new FrameLayout(null);
        RecordingView child = new RecordingView();
        input.addView(child, new FrameLayout.LayoutParams(100, 100));
        FrameLayout parent = new FrameLayout(null) {
            @Override
            protected void onMeasure(int widthMeasureSpec,
                    int heightMeasureSpec) {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                // The child has already measured, so its request stops at this
                // still-pending parent and must survive until layout clears it.
                child.requestLayout();
            }
        };
        parent.addView(input, new FrameLayout.LayoutParams(100, 100));
        decor.addView(parent, new FrameLayout.LayoutParams(100, 100));
        root.setView(decor);
        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            assertFalse(input.isLayoutRequested(),
                    "layout must consume the measure-time force-layout flag");
            child.requestLayout();
        });

        root.performTraversals(new Canvas(), 100, 100);

        assertTrue(root.isLayoutRequested(),
                "the global-layout request must reach the window root");
        assertTrue(root.tartineNeedsTraversal());
    }

    /**
     * A callback can make the host request a frame without dirtying the view
     * tree. The host clears its reusable surface before every requested draw,
     * so even a clean tree must be painted again rather than skipped.
     */
    @Test
    void hostRequestedTraversalRedrawsCleanTree() {
        ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        RecordingView child = new RecordingView();
        decor.addView(child);
        root.setView(decor);
        Canvas canvas = new Canvas();

        root.performTraversals(canvas, 100, 100);
        assertFalse(root.tartineNeedsTraversal());
        root.performTraversals(canvas, 100, 100);

        assertEquals(2, child.draws);
        assertFalse(root.tartineNeedsTraversal());
    }

    @Test
    void touchAndKeyEnterThroughTheWindowRoot() {
        ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        RecordingView child = new RecordingView();
        decor.addView(child);
        root.setView(decor);
        decor.measure(View.MeasureSpec.makeMeasureSpec(100,
                View.MeasureSpec.MODE_EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100,
                View.MeasureSpec.MODE_EXACTLY));
        decor.layout(0, 0, 100, 100);

        MotionEvent.PointerProperties properties =
                new MotionEvent.PointerProperties();
        properties.id = 0;
        MotionEvent.PointerCoords coords = new MotionEvent.PointerCoords();
        coords.x = 10;
        coords.y = 10;
        long now = 1_000L;
        MotionEvent down = MotionEvent.obtain(now, now,
                MotionEvent.ACTION_DOWN, 1,
                new MotionEvent.PointerProperties[] {properties},
                new MotionEvent.PointerCoords[] {coords}, 0, 0, 1.0f, 1.0f,
                0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);

        assertTrue(root.dispatchTouchEvent(down));
        assertEquals(1, child.downs);
        down.recycle();

        // Key events follow focus on device: make the child focusable, send
        // it a focus request, then dispatch through the window root.
        child.setFocusable(true);
        assertTrue(child.requestFocus());
        assertSame(child, decor.getFocusedChild());

        assertTrue(root.dispatchKeyEvent(new KeyEvent(now, now,
                KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A, 0, 0, 0, 30, 0,
                InputDevice.SOURCE_KEYBOARD)));
        assertEquals(1, child.keys);
    }

    @Test
    void focusedChildWithoutBoundsDoesNotConsumeKeys() {
        ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        RecordingView child = new RecordingView();
        child.setFocusable(true);
        decor.addView(child);
        root.setView(decor);

        // A view that requests focus before layout (as MediaController's
        // pause button does while its controller is GONE) has no bounds, so
        // AOSP's ViewGroup.dispatchKeyEvent skips the branch: Back must reach
        // the activity instead of a hidden controller.
        assertTrue(child.requestFocus());
        assertSame(child, decor.getFocusedChild());
        long now = 1_000L;
        assertFalse(root.dispatchKeyEvent(new KeyEvent(now, now,
                KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0, 0, 0, 1, 0,
                InputDevice.SOURCE_KEYBOARD)));
        assertEquals(0, child.keys);

        decor.measure(View.MeasureSpec.makeMeasureSpec(100,
                View.MeasureSpec.MODE_EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100,
                        View.MeasureSpec.MODE_EXACTLY));
        decor.layout(0, 0, 100, 100);

        assertTrue(root.dispatchKeyEvent(new KeyEvent(now, now,
                KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_A, 0, 0, 0, 30, 0,
                InputDevice.SOURCE_KEYBOARD)));
        assertEquals(1, child.keys);
    }

    @Test
    void hoverEntersThroughTheWindowRoot() {
        ViewRootImpl root = new ViewRootImpl(null);
        DecorView decor = new DecorView(null);
        HoverView child = new HoverView();
        decor.addView(child);
        root.setView(decor);
        decor.measure(View.MeasureSpec.makeMeasureSpec(100,
                View.MeasureSpec.MODE_EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100,
                View.MeasureSpec.MODE_EXACTLY));
        decor.layout(0, 0, 100, 100);

        MotionEvent.PointerProperties properties =
                new MotionEvent.PointerProperties();
        properties.id = 0;
        MotionEvent.PointerCoords coords = new MotionEvent.PointerCoords();
        coords.x = 10;
        coords.y = 10;
        long now = 1_000L;
        MotionEvent hover = MotionEvent.obtain(now, now,
                MotionEvent.ACTION_HOVER_MOVE, 1,
                new MotionEvent.PointerProperties[] {properties},
                new MotionEvent.PointerCoords[] {coords}, 0, 0, 1.0f, 1.0f,
                0, 0, InputDevice.SOURCE_MOUSE, 0);

        assertTrue(root.dispatchHoverEvent(hover));
        assertEquals(List.of(MotionEvent.ACTION_HOVER_ENTER,
                MotionEvent.ACTION_HOVER_MOVE), child.hoverActions);
        hover.recycle();
    }

    @Test
    void imeRequestsStartTheWindowEditorInputMethod() {
        android.content.Context context = new android.content.Context();
        ViewRootImpl root = new ViewRootImpl(context);
        java.util.List<CharSequence> commits = new java.util.ArrayList<>();
        View editor = new View(context) {
            @Override
            public android.view.inputmethod.InputConnection
                    onCreateInputConnection(
                            android.view.inputmethod.EditorInfo info) {
                return (android.view.inputmethod.InputConnection)
                        java.lang.reflect.Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {
                                    android.view.inputmethod.InputConnection.class
                                },
                                (proxy, method, args) -> {
                                    if (method.getName().equals("commitText")) {
                                        commits.add((CharSequence) args[0]);
                                        return true;
                                    }
                                    return method.getReturnType() == boolean.class
                                            ? false : null;
                                });
            }
        };
        root.setView(editor);
        root.getWindowInsetsController().show(WindowInsets.Type.ime());

        android.view.inputmethod.InputMethodManager manager =
                (android.view.inputmethod.InputMethodManager)
                context.getSystemService(
                        android.content.Context.INPUT_METHOD_SERVICE);
        assertTrue(manager.isActive(editor));
        assertTrue(manager.tartineCommitText("x"));
        assertEquals(1, commits.size());
    }

    @Test
    void viewsShareTheWindowInsetsControllerOnceAttached() {
        ViewRootImpl root = new ViewRootImpl(new android.content.Context());
        FrameLayout decor = new FrameLayout(null);
        View child = new View(null);
        decor.addView(child);
        root.setView(decor);

        assertNull(new View(null).getWindowInsetsController());
        assertSame(root.getWindowInsetsController(),
                child.getWindowInsetsController());
        assertSame(root.getWindowInsetsController(),
                root.getWindowInsetsController());
    }
}
