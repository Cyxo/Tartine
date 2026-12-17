package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.ResValue;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** AlertDialog presentation and button delivery through the activity decor. */
class AlertDialogTest {
    private static final int ACTIVITY_THEME = 0x7f0f0001;
    private static final int DIALOG_THEME = 0x7f0f0002;
    private static final int ALERT_STYLE = 0x7f0f0003;
    private static final int ATTR_ALERT_DIALOG_THEME = 0x01010309;
    private static final int ATTR_WINDOW_IS_FLOATING = 0x01010057;
    private static final int ATTR_ALERT_DIALOG_STYLE = 0x7f030001;
    private static final int ATTR_TOP_DARK = 0x7f030002;
    private static final int ATTR_CENTER_DARK = 0x7f030003;
    private static final int ATTR_BOTTOM_MEDIUM = 0x7f030004;

    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeAll
    static void installBackend() {
        GfxBackend.install(new RecordingBackend());
    }

    @BeforeEach
    void installHost() {
        host.putStyleAttribute(ACTIVITY_THEME, ATTR_ALERT_DIALOG_THEME,
                new ResValue(TypedValue.TYPE_REFERENCE, DIALOG_THEME, null,
                        DIALOG_THEME));
        host.putStyleAttribute(DIALOG_THEME, ATTR_WINDOW_IS_FLOATING,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_BOOLEAN, 1));
        host.putIdentifier("alertDialogStyle", "attr", "android",
                ATTR_ALERT_DIALOG_STYLE);
        host.putIdentifier("topDark", "attr", "android", ATTR_TOP_DARK);
        host.putIdentifier("centerDark", "attr", "android", ATTR_CENTER_DARK);
        host.putIdentifier("bottomMedium", "attr", "android",
                ATTR_BOTTOM_MEDIUM);
        host.putStyleAttribute(DIALOG_THEME, ATTR_ALERT_DIALOG_STYLE,
                new ResValue(TypedValue.TYPE_REFERENCE, ALERT_STYLE, null,
                        ALERT_STYLE));
        host.putStyleAttribute(ALERT_STYLE, ATTR_TOP_DARK,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff404040));
        host.putStyleAttribute(ALERT_STYLE, ATTR_CENTER_DARK,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff202020));
        host.putStyleAttribute(ALERT_STYLE, ATTR_BOTTOM_MEDIUM,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff606060));
        AppResources.install(host);
    }

    @AfterEach
    void clearHost() {
        AppResources.install(null);
    }

    @Test
    void neutralButtonDismissesThroughTheActivityDecor() {
        Activity activity = new Activity();
        activity.setTheme(ACTIVITY_THEME);
        TypedValue activityDialogTheme = new TypedValue();
        assertTrue(activity.getTheme().resolveAttribute(
                ATTR_ALERT_DIALOG_THEME, activityDialogTheme, true));
        assertEquals(DIALOG_THEME, activityDialogTheme.resourceId);
        View content = new View(activity);
        activity.setContentView(content);
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Warning")
                .setMessage("message")
                .setNeutralButton("OK", null)
                .create();
        TypedValue alertStyle = new TypedValue();
        assertTrue(dialog.getContext().getTheme().resolveAttribute(
                ATTR_ALERT_DIALOG_STYLE, alertStyle, true));
        assertEquals(ALERT_STYLE, alertStyle.resourceId);
        dialog.show();

        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        assertEquals(2, decor.getChildCount(),
                "the dialog decor overlays the activity content");
        measureAndLayout(decor, 480, 960);

        assertEquals(DIALOG_THEME, ((android.app.ContextThemeWrapper)
                dialog.getContext()).getThemeResId());
        assertTrue(dialog.getWindow().hasFeature(Window.FEATURE_NO_TITLE));
        TypedValue dialogTheme = new TypedValue();
        assertTrue(dialog.getContext().getTheme().resolveAttribute(
                ATTR_WINDOW_IS_FLOATING, dialogTheme, true));
        assertEquals(1, dialogTheme.data);
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT,
                dialog.getWindow().getAttributes().height,
                "a floating dialog wraps its content");
        View dialogDecor = dialog.getWindow().getDecorView();
        assertTrue(dialogDecor.getMeasuredHeight() < decor.getMeasuredHeight(),
                "the dialog does not fill the activity height");
        assertTrue(dialogDecor.getTop() > 0, "the dialog is centered");
        View button = findButton(dialogDecor);
        int expectedButtonHeight = Math.round(48 * activity.getResources()
                .getDisplayMetrics().density);
        assertEquals(expectedButtonHeight, button.getMeasuredHeight());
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
