package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.drawable.ColorDrawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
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
    private static final int STYLE_BUTTON = 0x7f0f0004;
    private static final int STYLE_TITLE = 0x7f0f0005;
    private static final int STYLE_MESSAGE = 0x7f0f0006;
    private static final int STYLE_TITLE_APPEARANCE = 0x7f0f0007;
    private static final int DIMEN_TITLE_HEIGHT = 0x7f060001;
    private static final int DIMEN_BUTTON_BAR_HEIGHT = 0x7f060002;
    private static final int ATTR_ALERT_DIALOG_THEME = 0x01010309;
    private static final int ATTR_WINDOW_IS_FLOATING = 0x01010057;
    private static final int ATTR_ALERT_DIALOG_STYLE = 0x7f030001;
    private static final int ATTR_TOP_DARK = 0x7f030002;
    private static final int ATTR_CENTER_DARK = 0x7f030003;
    private static final int ATTR_BOTTOM_MEDIUM = 0x7f030004;
    private static final int ATTR_WINDOW_TITLE_STYLE = 0x7f030005;
    private static final int ATTR_TEXT_APPEARANCE_MEDIUM = 0x7f030006;
    private static final int ATTR_BUTTON_BAR_BUTTON_STYLE = 0x7f030007;
    private static final int ATTR_FULL_BRIGHT = 0x7f030008;
    private static final int ATTR_FULL_DARK = 0x7f030009;
    private static final int ATTR_BACKGROUND = 0x010100D4;
    private static final int ATTR_TEXT_APPEARANCE = 0x01010034;
    private static final int ATTR_TEXT_SIZE = 0x01010095;
    private static final int ATTR_TEXT_COLOR = 0x01010098;
    private static final int ATTR_TEXT_COLOR_PRIMARY = 0x01010036;
    private static final int ATTR_MIN_WIDTH = 0x0101013F;
    private static final int ATTR_MIN_HEIGHT = 0x01010140;
    private static final int CLASSIC_ACTIVITY_THEME = 0x7f0f0008;
    private static final int CLASSIC_DIALOG_THEME = 0x7f0f0009;
    private static final int CLASSIC_ALERT_STYLE = 0x7f0f000A;
    private static final int CLASSIC_BUTTON = 0x7f0f000B;
    private static final int CLASSIC_TITLE = 0x7f0f000C;
    private static final int CLASSIC_MESSAGE = 0x7f0f000D;
    private static final int CLASSIC_BUTTON_BAR = 0x7f0f000E;
    private static final int ATTR_LAYOUT = 0x7f03000A;
    private static final int ATTR_BUTTON_BAR_STYLE = 0x7f03000B;
    private static final int ATTR_TEXT_APPEARANCE_LARGE = 0x7f03000C;
    private static final int HOLO_LAYOUT = 0x7f0b0001;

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
        host.putStyleAttribute(DIALOG_THEME, ATTR_WINDOW_TITLE_STYLE,
                FakeAppResourceHost.reference(STYLE_TITLE));
        host.putStyleAttribute(DIALOG_THEME, ATTR_TEXT_APPEARANCE_MEDIUM,
                FakeAppResourceHost.reference(STYLE_MESSAGE));
        host.putStyleAttribute(DIALOG_THEME, ATTR_BUTTON_BAR_BUTTON_STYLE,
                FakeAppResourceHost.reference(STYLE_BUTTON));
        host.putIdentifier("windowTitleStyle", "attr", "android",
                ATTR_WINDOW_TITLE_STYLE);
        host.putIdentifier("textAppearanceMedium", "attr", "android",
                ATTR_TEXT_APPEARANCE_MEDIUM);
        host.putIdentifier("buttonBarButtonStyle", "attr", "android",
                ATTR_BUTTON_BAR_BUTTON_STYLE);
        host.putIdentifier("alert_dialog_title_height", "dimen", "android",
                DIMEN_TITLE_HEIGHT);
        host.putIdentifier("alert_dialog_button_bar_height", "dimen",
                "android", DIMEN_BUTTON_BAR_HEIGHT);
        host.putIdentifier("layout", "attr", "android", ATTR_LAYOUT);
        host.putIdentifier("alert_dialog_holo", "layout", "android",
                HOLO_LAYOUT);
        host.putIdentifier("buttonBarStyle", "attr", "android",
                ATTR_BUTTON_BAR_STYLE);
        host.putIdentifier("textAppearanceLarge", "attr", "android",
                ATTR_TEXT_APPEARANCE_LARGE);
        host.putStyleAttribute(ALERT_STYLE, ATTR_LAYOUT,
                FakeAppResourceHost.reference(HOLO_LAYOUT));
        host.putValue(DIMEN_TITLE_HEIGHT,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x4001));
        host.putValue(DIMEN_BUTTON_BAR_HEIGHT,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x3001));
        // Widget.Holo.Button.Borderless.Small: transparent selectable
        // background, 14sp white text, 48dip minimum height, 64dip minimum
        // width (values/styles_holo.xml, android-14.0.0_r1).
        host.putStyleAttribute(STYLE_BUTTON, ATTR_BACKGROUND,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0x00000000));
        host.putStyleAttribute(STYLE_BUTTON, ATTR_TEXT_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x0e02));
        host.putStyleAttribute(STYLE_BUTTON, ATTR_TEXT_COLOR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xffffffff));
        host.putStyleAttribute(STYLE_BUTTON, ATTR_MIN_HEIGHT,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x3001));
        host.putStyleAttribute(STYLE_BUTTON, ATTR_MIN_WIDTH,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x4001));
        // DialogWindowTitle.Holo -> TextAppearance.Holo.DialogWindowTitle
        // (22sp holo blue).
        host.putStyleAttribute(STYLE_TITLE, ATTR_TEXT_APPEARANCE,
                FakeAppResourceHost.reference(STYLE_TITLE_APPEARANCE));
        host.putStyleAttribute(STYLE_TITLE_APPEARANCE, ATTR_TEXT_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x1602));
        host.putStyleAttribute(STYLE_TITLE_APPEARANCE, ATTR_TEXT_COLOR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff33b5e5));
        // TextAppearance.Medium (18sp light primary text).
        host.putStyleAttribute(STYLE_MESSAGE, ATTR_TEXT_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x1202));
        host.putStyleAttribute(STYLE_MESSAGE, ATTR_TEXT_COLOR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xffe6e6e6));
        host.putIdentifier("alertDialogStyle", "attr", "android",
                ATTR_ALERT_DIALOG_STYLE);
        host.putIdentifier("topDark", "attr", "android", ATTR_TOP_DARK);
        host.putIdentifier("centerDark", "attr", "android", ATTR_CENTER_DARK);
        host.putIdentifier("bottomMedium", "attr", "android",
                ATTR_BOTTOM_MEDIUM);
        host.putIdentifier("fullBright", "attr", "android", ATTR_FULL_BRIGHT);
        host.putIdentifier("fullDark", "attr", "android", ATTR_FULL_DARK);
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
        host.putStyleAttribute(ALERT_STYLE, ATTR_FULL_BRIGHT,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff505050));
        host.putStyleAttribute(ALERT_STYLE, ATTR_FULL_DARK,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff101010));
        // Classic Theme.Dialog.Alert: alertDialogStyle = AlertDialog (no
        // layout attr), textAppearanceLarge/Medium are 22sp/18sp with the
        // theme's primary text color, and buttonBarButtonStyle resolves to
        // Widget.Button without a forced text size or minimum height.
        host.putStyleAttribute(CLASSIC_ACTIVITY_THEME, ATTR_ALERT_DIALOG_THEME,
                new ResValue(TypedValue.TYPE_REFERENCE, CLASSIC_DIALOG_THEME,
                        null, CLASSIC_DIALOG_THEME));
        host.putStyleAttribute(CLASSIC_DIALOG_THEME, ATTR_WINDOW_IS_FLOATING,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_BOOLEAN, 1));
        host.putStyleAttribute(CLASSIC_DIALOG_THEME,
                ATTR_TEXT_APPEARANCE_LARGE,
                FakeAppResourceHost.reference(CLASSIC_TITLE));
        host.putStyleAttribute(CLASSIC_DIALOG_THEME,
                ATTR_TEXT_APPEARANCE_MEDIUM,
                FakeAppResourceHost.reference(CLASSIC_MESSAGE));
        host.putStyleAttribute(CLASSIC_DIALOG_THEME, ATTR_BUTTON_BAR_BUTTON_STYLE,
                FakeAppResourceHost.reference(CLASSIC_BUTTON));
        host.putStyleAttribute(CLASSIC_DIALOG_THEME, ATTR_BUTTON_BAR_STYLE,
                FakeAppResourceHost.reference(CLASSIC_BUTTON_BAR));
        host.putStyleAttribute(CLASSIC_DIALOG_THEME, ATTR_ALERT_DIALOG_STYLE,
                new ResValue(TypedValue.TYPE_REFERENCE, CLASSIC_ALERT_STYLE,
                        null, CLASSIC_ALERT_STYLE));
        host.putStyleAttribute(CLASSIC_DIALOG_THEME, ATTR_TEXT_COLOR_PRIMARY,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xffdddddd));
        host.putStyleAttribute(CLASSIC_TITLE, ATTR_TEXT_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x1602));
        host.putStyleAttribute(CLASSIC_MESSAGE, ATTR_TEXT_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x1202));
        host.putStyleAttribute(CLASSIC_BUTTON_BAR, ATTR_BACKGROUND,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff999999));
        host.putStyleAttribute(CLASSIC_BUTTON, ATTR_BACKGROUND,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xffcccccc));
        host.putStyleAttribute(CLASSIC_BUTTON, ATTR_TEXT_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 0x1002));
        host.putStyleAttribute(CLASSIC_BUTTON, ATTR_TEXT_COLOR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff222222));
        host.putStyleAttribute(CLASSIC_ALERT_STYLE, ATTR_TOP_DARK,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff404040));
        host.putStyleAttribute(CLASSIC_ALERT_STYLE, ATTR_CENTER_DARK,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff202020));
        host.putStyleAttribute(CLASSIC_ALERT_STYLE, ATTR_BOTTOM_MEDIUM,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff606060));
        host.putStyleAttribute(CLASSIC_ALERT_STYLE, ATTR_FULL_BRIGHT,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff505050));
        host.putStyleAttribute(CLASSIC_ALERT_STYLE, ATTR_FULL_DARK,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff101010));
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

        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        View button = findButton(dialogDecor);
        Button typedButton = assertInstanceOf(Button.class, button);
        assertSame(dialog.getContext(), button.getContext(),
                "buttons are built from the dialog's themed context");
        ColorDrawable buttonBackground = assertInstanceOf(
                ColorDrawable.class, button.getBackground());
        assertEquals(0, buttonBackground.getColor(),
                "borderless button background is transparent");
        float density = metrics.density;
        assertEquals(14.0f * metrics.scaledDensity,
                typedButton.getTextSize(), 0.01f,
                "buttonBarButtonStyle supplies 14sp button text");
        assertEquals(0xffffffff, typedButton.getCurrentTextColor());
        assertEquals(Math.round(48 * density),
                button.getMinimumHeight());
        assertEquals(Math.round(64 * density), button.getMinimumWidth());
        int expectedButtonHeight = Math.round(48 * density);
        assertEquals(expectedButtonHeight, button.getMeasuredHeight());

        TextView title = findByText(dialogDecor, "Warning");
        assertEquals(22.0f * metrics.scaledDensity,
                title.getTextSize(), 0.01f,
                "windowTitleStyle supplies the 22sp title");
        assertEquals(0xff33b5e5, title.getCurrentTextColor(),
                "the Holo dialog title is holo blue");
        assertEquals(Math.round(64 * density), title.getMinimumHeight());
        ColorDrawable titleBackground = assertInstanceOf(
                ColorDrawable.class, title.getBackground());
        assertEquals(0xff404040, titleBackground.getColor(),
                "the title draws the topDark panel background");

        TextView message = findByText(dialogDecor, "message");
        assertEquals(18.0f * metrics.scaledDensity,
                message.getTextSize(), 0.01f,
                "textAppearanceMedium supplies the 18sp message");
        assertEquals(0xffe6e6e6, message.getCurrentTextColor());
        assertEquals(Math.round(16 * density), message.getPaddingLeft());
        assertEquals(Math.round(16 * density), message.getPaddingRight());
        assertEquals(Math.round(8 * density), message.getPaddingTop());
        assertEquals(Math.round(8 * density), message.getPaddingBottom());
        View contentPanel = (View) message.getParent();
        assertInstanceOf(android.widget.LinearLayout.class, contentPanel);
        assertEquals(Math.round(64 * density),
                contentPanel.getMinimumHeight());
        ColorDrawable contentBackground = assertInstanceOf(
                ColorDrawable.class, contentPanel.getBackground());
        assertEquals(0xff202020, contentBackground.getColor(),
                "the content draws the centerDark panel background");

        View buttonPanel = (View) button.getParent();
        assertEquals(Math.round(48 * density),
                buttonPanel.getMinimumHeight());
        ColorDrawable buttonsBackground = assertInstanceOf(
                ColorDrawable.class, buttonPanel.getBackground());
        assertEquals(0xff606060, buttonsBackground.getColor(),
                "the button bar draws the bottomMedium panel background");

        int[] center = centerIn(decor, button);
        long now = android.os.SystemClock.uptimeMillis();
        activity.dispatchTouchEvent(MotionEvent.obtain(now, now,
                MotionEvent.ACTION_DOWN, center[0], center[1], 0));
        activity.dispatchTouchEvent(MotionEvent.obtain(now, now + 1,
                MotionEvent.ACTION_UP, center[0], center[1], 0));

        assertFalse(dialog.isShowing(), "OK dismisses the dialog");
        assertEquals(1, decor.getChildCount());
    }

    @Test
    void buttonsFollowNegativeNeutralPositiveOrder() {
        Activity activity = new Activity();
        activity.setTheme(ACTIVITY_THEME);
        activity.setContentView(new View(activity));
        new AlertDialog.Builder(activity)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Later", null)
                .setPositiveButton("OK", null)
                .show();
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        measureAndLayout(decor, 480, 960);
        List<String> labels = new ArrayList<>();
        for (View view : descendants(decor)) {
            if (view instanceof Button button) {
                labels.add(button.getText().toString());
            }
        }
        assertEquals(List.of("Cancel", "Later", "OK"), labels,
                "alert_dialog_holo.xml orders button2, button3, button1");
    }

    @Test
    void classicAlertDialogUsesClassicLayoutAndCentersSingleButton() {
        Activity activity = new Activity();
        activity.setTheme(CLASSIC_ACTIVITY_THEME);
        activity.setContentView(new View(activity));
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Warning")
                .setMessage("message")
                .setPositiveButton("OK", null)
                .create();
        dialog.show();
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        measureAndLayout(decor, 480, 960);

        View dialogDecor = dialog.getWindow().getDecorView();
        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        float density = metrics.density;

        TextView title = findByText(dialogDecor, "Warning");
        assertEquals(22.0f * metrics.scaledDensity, title.getTextSize(),
                0.01f, "textAppearanceLarge supplies the classic 22sp title");
        assertEquals(0xffdddddd, title.getCurrentTextColor(),
                "classic TextAppearance.Large leaves the theme text color");
        View titleTemplate = (View) title.getParent();
        View topPanel = (View) titleTemplate.getParent();
        View parent = (View) topPanel.getParent();
        assertEquals(Math.round(3 * density), parent.getPaddingLeft());
        assertEquals(Math.round(9 * density), parent.getPaddingTop());
        assertEquals(Math.round(1 * density), parent.getPaddingRight());
        assertEquals(Math.round(3 * density), parent.getPaddingBottom());
        LinearLayout.LayoutParams templateParams =
                (LinearLayout.LayoutParams) titleTemplate.getLayoutParams();
        assertEquals(Math.round(10 * density), templateParams.leftMargin);
        assertEquals(Math.round(6 * density), templateParams.topMargin);
        assertEquals(Math.round(10 * density), templateParams.rightMargin);
        assertEquals(Math.round(9 * density), templateParams.bottomMargin);
        assertEquals(Math.round(54 * density), topPanel.getMinimumHeight());
        ColorDrawable titleBackground = assertInstanceOf(
                ColorDrawable.class, topPanel.getBackground());
        assertEquals(0xff404040, titleBackground.getColor(),
                "the classic topPanel draws the topDark background");

        TextView message = findByText(dialogDecor, "message");
        assertEquals(18.0f * metrics.scaledDensity, message.getTextSize(),
                0.01f);
        assertEquals(0xffdddddd, message.getCurrentTextColor());
        assertEquals(Math.round(5 * density), message.getPaddingLeft());
        assertEquals(Math.round(5 * density), message.getPaddingTop());
        assertEquals(Math.round(5 * density), message.getPaddingRight());
        assertEquals(Math.round(5 * density), message.getPaddingBottom());
        ScrollView scroll = assertInstanceOf(ScrollView.class,
                message.getParent());
        assertEquals(Math.round(14 * density), scroll.getPaddingLeft());
        assertEquals(Math.round(2 * density), scroll.getPaddingTop());
        assertEquals(Math.round(10 * density), scroll.getPaddingRight());
        assertEquals(Math.round(12 * density), scroll.getPaddingBottom());
        View contentPanel = (View) scroll.getParent();
        assertEquals(0, contentPanel.getMinimumHeight(),
                "classic contentPanel has no minimum height");
        ColorDrawable contentBackground = assertInstanceOf(
                ColorDrawable.class, contentPanel.getBackground());
        assertEquals(0xff202020, contentBackground.getColor());

        Button button = assertInstanceOf(Button.class, findButton(dialogDecor));
        assertSame(dialog.getContext(), button.getContext());
        assertEquals(16.0f * metrics.scaledDensity, button.getTextSize(),
                0.01f, "classic buttons keep their style's own text size");
        assertEquals(0xff222222, button.getCurrentTextColor());
        ColorDrawable buttonBackground = assertInstanceOf(
                ColorDrawable.class, button.getBackground());
        assertEquals(0xffcccccc, buttonBackground.getColor(),
                "the classic button keeps Widget.Button's btn_default chain");
        assertEquals(0, button.getMinimumHeight(),
                "the classic layout imposes no 48dp button minimum height");
        LinearLayout buttonBar = assertInstanceOf(LinearLayout.class,
                button.getParent());
        assertEquals(Math.round(2 * density), buttonBar.getPaddingLeft());
        assertEquals(Math.round(4 * density), buttonBar.getPaddingTop());
        assertEquals(Math.round(2 * density), buttonBar.getPaddingRight());
        assertEquals(Math.round(1 * density), buttonBar.getPaddingBottom());
        ColorDrawable barBackground = assertInstanceOf(
                ColorDrawable.class, buttonBar.getBackground());
        assertEquals(0xff999999, barBackground.getColor(),
                "the classic button bar draws ?buttonBarStyle's background");
        View buttonPanel = (View) buttonBar.getParent();
        assertEquals(Math.round(54 * density), buttonPanel.getMinimumHeight());
        ColorDrawable panelBackground = assertInstanceOf(
                ColorDrawable.class, buttonPanel.getBackground());
        assertEquals(0xff606060, panelBackground.getColor());

        assertEquals(3, buttonBar.getChildCount());
        View leftSpacer = buttonBar.getChildAt(0);
        View rightSpacer = buttonBar.getChildAt(2);
        assertInstanceOf(LinearLayout.class, leftSpacer,
                "AOSP alert_dialog.xml spacer1 is an empty LinearLayout");
        assertInstanceOf(LinearLayout.class, rightSpacer,
                "AOSP alert_dialog.xml spacer2 is an empty LinearLayout");
        assertTrue(buttonBar.isMeasureWithLargestChildEnabled(),
                "ButtonBar sets measureWithLargestChild");
        assertEquals(View.VISIBLE, leftSpacer.getVisibility());
        assertEquals(View.VISIBLE, rightSpacer.getVisibility());
        LinearLayout.LayoutParams buttonParams =
                (LinearLayout.LayoutParams) button.getLayoutParams();
        assertEquals(0.5f, buttonParams.weight, 0.001f);
        assertEquals(Gravity.CENTER_HORIZONTAL, buttonParams.gravity);
        int innerWidth = buttonBar.getWidth()
                - buttonBar.getPaddingLeft() - buttonBar.getPaddingRight();
        assertTrue(Math.abs(innerWidth - button.getWidth() * 2) <= 2,
                "a single classic button fills 50% of the bar");
        int buttonCenter = button.getLeft() + button.getWidth() / 2;
        int barCenter = buttonBar.getPaddingLeft() + innerWidth / 2;
        assertTrue(Math.abs(buttonCenter - barCenter) <= 2,
                "a single classic button is horizontally centered");

        int[] center = centerIn(decor, button);
        long now = android.os.SystemClock.uptimeMillis();
        activity.dispatchTouchEvent(MotionEvent.obtain(now, now,
                MotionEvent.ACTION_DOWN, center[0], center[1], 0));
        activity.dispatchTouchEvent(MotionEvent.obtain(now, now + 1,
                MotionEvent.ACTION_UP, center[0], center[1], 0));
        assertFalse(dialog.isShowing(), "OK dismisses the classic dialog");
        assertEquals(1, decor.getChildCount());
    }

    @Test
    void classicButtonsFollowPositiveNeutralNegativeOrder() {
        Activity activity = new Activity();
        activity.setTheme(CLASSIC_ACTIVITY_THEME);
        activity.setContentView(new View(activity));
        new AlertDialog.Builder(activity)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Later", null)
                .setPositiveButton("OK", null)
                .show();
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        measureAndLayout(decor, 480, 960);
        List<String> labels = new ArrayList<>();
        for (View view : descendants(decor)) {
            if (view instanceof Button button) {
                labels.add(button.getText().toString());
            }
        }
        assertEquals(List.of("OK", "Later", "Cancel"), labels,
                "alert_dialog.xml orders button1, button3, button2");
    }

    private static void measureAndLayout(View view, int width, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width,
                        View.MeasureSpec.MODE_EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height,
                        View.MeasureSpec.MODE_EXACTLY));
        view.layout(0, 0, width, height);
    }

    private static List<View> descendants(View root) {
        List<View> views = new ArrayList<>();
        collect(root, views);
        return views;
    }

    private static void collect(View root, List<View> views) {
        views.add(root);
        if (root instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                collect(group.getChildAt(i), views);
            }
        }
    }

    private static TextView findByText(View root, String text) {
        for (View view : descendants(root)) {
            if (view instanceof TextView textView
                    && text.contentEquals(textView.getText())) {
                return textView;
            }
        }
        return null;
    }

    private static View findButton(View root) {
        for (View view : descendants(root)) {
            if (view instanceof Button) {
                return view;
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
