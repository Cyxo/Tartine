package tartine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.os.Looper;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewRootImpl;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tartine.graphics.HostDisplay;

/** Pins host-side keyboard and hover translation by {@link HostInput}. */
class HostInputTest {

    /** Attaching a tree needs the process main looper, as on a device. */
    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    @Test
    void escapeMapsToAndroidBack() {
        assertEquals(KeyEvent.KEYCODE_BACK, HostInput.keyCode(256));
    }

    @Test
    void keyLabelWinsOverTheUsPositionOnNonUsLayouts() {
        // GLFW_KEY_Q on an AZERTY host is the key labelled A (and the key
        // labelled Q sits at GLFW_KEY_A). Shortcuts follow the label.
        assertEquals(KeyEvent.KEYCODE_A, HostInput.keyCode(81, "a"));
        assertEquals(KeyEvent.KEYCODE_Q, HostInput.keyCode(65, "q"));
    }

    @Test
    void unnamedKeysKeepTheUsPositionMapping() {
        assertEquals(KeyEvent.KEYCODE_DPAD_LEFT, HostInput.keyCode(263, null));
        assertEquals(KeyEvent.KEYCODE_MOVE_HOME, HostInput.keyCode(268, ""));
        assertEquals(KeyEvent.KEYCODE_A, HostInput.keyCode(65, null));
    }

    @Test
    void cursorLeaveEndsTheHoverSessionOnce() {
        HoverView view = new HoverView();
        HostInput input = new HostInput(rootFor(view));

        input.handle(new HostDisplay.CursorMoved(10, 20));
        input.handle(new HostDisplay.CursorEntered(false));
        input.handle(new HostDisplay.CursorEntered(false));

        assertEquals(List.of(MotionEvent.ACTION_HOVER_ENTER,
                MotionEvent.ACTION_HOVER_EXIT), view.actions);
    }

    @Test
    void secondEntryStartsNewHoverSession() {
        HoverView view = new HoverView();
        HostInput input = new HostInput(rootFor(view));

        input.handle(new HostDisplay.CursorMoved(10, 20));
        input.handle(new HostDisplay.CursorEntered(false));
        input.handle(new HostDisplay.CursorEntered(true));
        input.handle(new HostDisplay.CursorMoved(11, 21));

        assertEquals(List.of(MotionEvent.ACTION_HOVER_ENTER,
                MotionEvent.ACTION_HOVER_EXIT,
                MotionEvent.ACTION_HOVER_ENTER), view.actions);
    }

    @Test
    void losingWindowFocusEndsTheHoverSession() {
        HoverView view = new HoverView();
        HostInput input = new HostInput(rootFor(view));

        input.handle(new HostDisplay.CursorMoved(10, 20));
        input.handle(new HostDisplay.FocusChanged(false));

        assertEquals(List.of(MotionEvent.ACTION_HOVER_ENTER,
                MotionEvent.ACTION_HOVER_EXIT), view.actions);
    }

    @Test
    void leaveDuringButtonPressKeepsTheTouchStreamOnly() {
        HoverView view = new HoverView();
        HostInput input = new HostInput(rootFor(view));

        input.handle(new HostDisplay.CursorMoved(10, 20));
        input.handle(new HostDisplay.Button(0, HostDisplay.Action.PRESS, 0));
        input.handle(new HostDisplay.CursorEntered(false));
        input.handle(new HostDisplay.Button(0, HostDisplay.Action.RELEASE, 0));
        input.handle(new HostDisplay.CursorEntered(true));
        input.handle(new HostDisplay.CursorMoved(11, 21));

        assertEquals(List.of(MotionEvent.ACTION_HOVER_ENTER,
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP,
                MotionEvent.ACTION_HOVER_ENTER), view.actions);
    }

    @Test
    void primaryDragIsDeliveredAsTouchGesture() {
        HoverView view = new HoverView();
        HostInput input = new HostInput(rootFor(view));

        input.handle(new HostDisplay.CursorMoved(10, 20));
        input.handle(new HostDisplay.Button(0, HostDisplay.Action.PRESS, 0));
        input.handle(new HostDisplay.CursorMoved(10, 60));
        input.handle(new HostDisplay.Button(0, HostDisplay.Action.RELEASE, 0));

        assertEquals(List.of(MotionEvent.ACTION_HOVER_ENTER,
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE,
                MotionEvent.ACTION_UP), view.actions);
        assertEquals(List.of(InputDevice.SOURCE_MOUSE,
                InputDevice.SOURCE_TOUCHSCREEN, InputDevice.SOURCE_TOUCHSCREEN,
                InputDevice.SOURCE_TOUCHSCREEN), view.sources);
        assertEquals(List.of(MotionEvent.TOOL_TYPE_MOUSE,
                MotionEvent.TOOL_TYPE_FINGER, MotionEvent.TOOL_TYPE_FINGER,
                MotionEvent.TOOL_TYPE_FINGER), view.toolTypes);
    }

    @Test
    void secondaryButtonStaysMouseGesture() {
        HoverView view = new HoverView();
        HostInput input = new HostInput(rootFor(view));

        input.handle(new HostDisplay.Button(1, HostDisplay.Action.PRESS, 0));
        input.handle(new HostDisplay.CursorMoved(10, 60));
        input.handle(new HostDisplay.Button(1, HostDisplay.Action.RELEASE, 0));

        assertEquals(List.of(MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP), view.actions);
        assertEquals(List.of(InputDevice.SOURCE_MOUSE,
                InputDevice.SOURCE_MOUSE, InputDevice.SOURCE_MOUSE),
                view.sources);
        assertEquals(List.of(MotionEvent.TOOL_TYPE_MOUSE,
                MotionEvent.TOOL_TYPE_MOUSE, MotionEvent.TOOL_TYPE_MOUSE),
                view.toolTypes);
    }

    private static ViewRootImpl rootFor(View view) {
        ViewRootImpl root = new ViewRootImpl(null);
        root.setView(view);
        return root;
    }

    /** Records the motion events that reach the view through the chain. */
    private static final class HoverView extends View {
        final List<Integer> actions = new ArrayList<>();
        final List<Integer> sources = new ArrayList<>();
        final List<Integer> toolTypes = new ArrayList<>();

        HoverView() {
            super(null);
        }

        @Override
        public boolean onHoverEvent(MotionEvent event) {
            record(event);
            return true;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            record(event);
            return true;
        }

        private void record(MotionEvent event) {
            actions.add(event.getAction());
            sources.add(event.getSource());
            toolTypes.add(event.getToolType(0));
        }
    }
}
