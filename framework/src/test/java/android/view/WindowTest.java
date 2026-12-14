package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.StateSet;
import android.util.TypedValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.PackageConfig;

/** Window chrome state that is visible through its decor. */
class WindowTest {

    private static final int CLASSIC_THEME = 0x7f010001;
    private static final int NO_TITLE_THEME = 0x7f010002;
    private static final int HOLO_THEME = 0x7f010003;
    private static final int TITLE_STYLE = 0x7f020001;
    private static final int TITLE_BACKGROUND_STYLE = 0x7f020002;
    private static final int ACTION_BAR_STYLE = 0x7f020003;
    private static final int OVERFLOW_STYLE = 0x7f020004;
    private static final int TITLE_BAR_HEIGHT = 40;
    private static final int ACTION_BAR_HEIGHT = 60;
    private static final int OVERFLOW_MIN_WIDTH = 70;

    private static final int ATTR_WINDOW_NO_TITLE = 0x01010056;
    private static final int ATTR_WINDOW_TITLE_SIZE = 0x0101005a;
    private static final int ATTR_WINDOW_TITLE_STYLE = 0x0101005b;
    private static final int ATTR_WINDOW_TITLE_BACKGROUND_STYLE = 0x0101005c;
    private static final int ATTR_BACKGROUND = 0x010100d4;
    private static final int ATTR_TEXT_SIZE = 0x01010095;
    private static final int ATTR_TEXT_COLOR = 0x01010098;
    private static final int ATTR_WINDOW_ACTION_BAR = 0x010102cd;
    private static final int ATTR_ACTION_BAR_STYLE = 0x010102ce;
    private static final int ATTR_ACTION_OVERFLOW_BUTTON_STYLE = 0x010102f6;
    private static final int ATTR_HEIGHT = 0x01010155;
    private static final int ATTR_TITLE_TEXT_STYLE = 0x010102f8;
    private static final int ATTR_DISPLAY_OPTIONS = 0x010102d0;
    private static final int ATTR_MIN_WIDTH = 0x0101013f;

    @AfterEach
    void clearResources() {
        AppResources.install(null);
        PackageConfig.reset();
    }

    @Test
    void backgroundDrawableReplacesTheDecorBackground() {
        Window window = new Window(new Context());
        ColorDrawable transparent = new ColorDrawable(0);

        window.setBackgroundDrawable(transparent);

        assertSame(transparent, window.getBackgroundDrawable());
        assertSame(transparent, window.getDecorView().getBackground());

        window.setBackgroundDrawable(null);
        assertNull(window.getDecorView().getBackground());
    }

    @Test
    void classicThemeInstallsTitleBarAboveContent() {
        Context context = classicContext();
        Window window = new Window(context);
        View content = new View(context);
        window.setContentView(content);

        DecorView decor = (DecorView) window.getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400,
                View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(800,
                View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);

        assertTrue(decor.isTitleBarVisible());
        assertEquals(TITLE_BAR_HEIGHT, content.getTop());
        assertEquals(800 - TITLE_BAR_HEIGHT, content.getMeasuredHeight());
    }

    @Test
    void windowNoTitleThemeLeavesTheWholeFrameToContent() {
        Context context = classicContext();
        context.getTheme().applyStyle(NO_TITLE_THEME, true);
        Window window = new Window(context);
        View content = new View(context);
        window.setContentView(content);

        DecorView decor = (DecorView) window.getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400,
                View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(800,
                View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);

        assertFalse(decor.isTitleBarVisible());
        assertEquals(0, content.getTop());
        assertEquals(800, content.getMeasuredHeight());
    }

    @Test
    void featureNoTitleHidesTheClassicTitleBar() {
        Context context = classicContext();
        Window window = new Window(context);
        window.requestFeature(Window.FEATURE_NO_TITLE);
        View content = new View(context);
        window.setContentView(content);

        DecorView decor = (DecorView) window.getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400,
                View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(800,
                View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);

        assertFalse(decor.isTitleBarVisible());
        assertEquals(0, content.getTop());
        assertEquals(800, content.getMeasuredHeight());
    }

    @Test
    void titleAndIconAreRecordedForTheTitleBar() {
        Window window = new Window(classicContext());

        window.setTitle("Example");

        assertEquals("Example", window.getTitle());
        Drawable icon = new ColorDrawable(0xff336699);
        window.setIcon(icon);
        assertSame(icon, window.getIcon());
    }

    @Test
    void holoThemeInstallsAnActionBarAboveContent() {
        Context context = holoContext();
        Window window = new Window(context);
        View content = new View(context);
        window.setContentView(content);

        DecorView decor = (DecorView) window.getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400,
                View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(800,
                View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);

        assertTrue(decor.isActionBarVisible());
        assertFalse(decor.isTitleBarVisible(),
                "the Holo action bar replaces the classic title strip");
        assertEquals(ACTION_BAR_HEIGHT, content.getTop());
        assertEquals(800 - ACTION_BAR_HEIGHT, content.getMeasuredHeight());
    }

    @Test
    void featureNoTitleHidesTheHoloActionBar() {
        Context context = holoContext();
        Window window = new Window(context);
        window.requestFeature(Window.FEATURE_NO_TITLE);
        View content = new View(context);
        window.setContentView(content);

        DecorView decor = (DecorView) window.getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400,
                View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(800,
                View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);

        assertFalse(decor.isActionBarVisible());
        assertEquals(0, content.getTop());
        assertEquals(800, content.getMeasuredHeight());
    }

    @Test
    void hardwareAcceleratedWindowPublishesAcceleratedDrawableState() {
        PackageConfig.install("com.example.app", 36,
                ApplicationInfo.FLAG_HARDWARE_ACCELERATED);
        Window window = new Window(new Context());

        boolean accelerated = false;
        for (int state : window.getDecorView().getDrawableState()) {
            accelerated |= state == StateSet.STATE_ACCELERATED;
        }

        assertTrue(accelerated,
                "the platform background selector needs state_accelerated");
    }

    private static Context holoContext() {
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putStyleAttribute(HOLO_THEME, ATTR_WINDOW_ACTION_BAR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_BOOLEAN, -1));
        host.putStyleAttribute(HOLO_THEME, ATTR_ACTION_BAR_STYLE,
                FakeAppResourceHost.reference(ACTION_BAR_STYLE));
        host.putStyleAttribute(HOLO_THEME, ATTR_ACTION_OVERFLOW_BUTTON_STYLE,
                FakeAppResourceHost.reference(OVERFLOW_STYLE));
        host.putStyleAttribute(ACTION_BAR_STYLE, ATTR_BACKGROUND,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff000000));
        host.putStyleAttribute(ACTION_BAR_STYLE, ATTR_HEIGHT,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION,
                        ACTION_BAR_HEIGHT << 8));
        host.putStyleAttribute(ACTION_BAR_STYLE, ATTR_TITLE_TEXT_STYLE,
                FakeAppResourceHost.reference(TITLE_STYLE));
        host.putStyleAttribute(ACTION_BAR_STYLE, ATTR_DISPLAY_OPTIONS,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_DEC, 0x0b));
        host.putStyleAttribute(TITLE_STYLE, ATTR_TEXT_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 18 << 8));
        host.putStyleAttribute(TITLE_STYLE, ATTR_TEXT_COLOR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xffffffff));
        host.putStyleAttribute(OVERFLOW_STYLE, ATTR_MIN_WIDTH,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION,
                        OVERFLOW_MIN_WIDTH << 8));
        AppResources.install(host);
        Context context = new Context();
        context.getTheme().applyStyle(HOLO_THEME, true);
        return context;
    }

    private static Context classicContext() {
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putStyleAttribute(CLASSIC_THEME, ATTR_WINDOW_TITLE_STYLE,
                FakeAppResourceHost.reference(TITLE_STYLE));
        host.putStyleAttribute(CLASSIC_THEME,
                ATTR_WINDOW_TITLE_BACKGROUND_STYLE,
                FakeAppResourceHost.reference(TITLE_BACKGROUND_STYLE));
        host.putStyleAttribute(CLASSIC_THEME, ATTR_WINDOW_TITLE_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION,
                        TITLE_BAR_HEIGHT << 8));
        host.putStyleAttribute(TITLE_STYLE, ATTR_TEXT_SIZE,
                FakeAppResourceHost.typed(TypedValue.TYPE_DIMENSION, 18 << 8));
        host.putStyleAttribute(TITLE_STYLE, ATTR_TEXT_COLOR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xffffffff));
        host.putStyleAttribute(TITLE_BACKGROUND_STYLE, ATTR_BACKGROUND,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xff112233));
        host.putStyleAttribute(NO_TITLE_THEME, ATTR_WINDOW_NO_TITLE,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_BOOLEAN, -1));
        AppResources.install(host);
        Context context = new Context();
        context.getTheme().applyStyle(CLASSIC_THEME, true);
        return context;
    }
}
