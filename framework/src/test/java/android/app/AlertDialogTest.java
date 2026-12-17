package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** AlertDialog presentation and button delivery through the activity decor. */
class AlertDialogTest {

    @BeforeAll
    static void installBackend() {
        GfxBackend.install(new RecordingBackend());
    }

    @Test
    void neutralButtonDismissesThroughTheActivityDecor() {
        Activity activity = new Activity();
        View content = new View(activity);
        activity.setContentView(content);
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Warning")
                .setMessage("message")
                .setNeutralButton("OK", null)
                .show();

        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        assertEquals(2, decor.getChildCount(),
                "the dialog decor overlays the activity content");
        measureAndLayout(decor, 480, 960);

        View dialogDecor = dialog.getWindow().getDecorView();
        View button = findButton(dialogDecor);
        int[] center = centerIn(decor, button);
        long now = android.os.SystemClock.uptimeMillis();
        activity.dispatchTouchEvent(MotionEvent.obtain(now, now,
                MotionEvent.ACTION_DOWN, center[0], center[1], 0));
        activity.dispatchTouchEvent(MotionEvent.obtain(now, now + 1,
                MotionEvent.ACTION_UP, center[0], center[1], 0));

        assertFalse(dialog.isShowing(), "OK dismisses the dialog");
        assertEquals(1, decor.getChildCount());
    }

    private static void measureAndLayout(View view, int width, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width,
                        View.MeasureSpec.MODE_EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height,
                        View.MeasureSpec.MODE_EXACTLY));
        view.layout(0, 0, width, height);
    }

    private static View findButton(View root) {
        if (root instanceof android.widget.Button) {
            return root;
        }
        if (root instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findButton(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** The child's center converted into the root's coordinate space. */
    private static int[] centerIn(View root, View child) {
        int x = child.getLeft() + child.getWidth() / 2;
        int y = child.getTop() + child.getHeight() / 2;
        View current = child;
        while (!current.equals(root) && current.getParent() instanceof View parent) {
            current = (View) parent;
            x += current.getLeft();
            y += current.getTop();
        }
        return new int[] {x, y};
    }
}
