package android.view;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.res.TypedArray;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

/**
 * Tartine: minimal shell window. The device concrete is PhoneWindow,
 * created in AOSP Activity.attach (core/java/android/app/Activity.java
 * line 8969 {@code mWindow = new PhoneWindow(this, ...)}); until the
 * desktop windowing stack owns Activity content, the shell lazily owns
 * one concrete Window per Activity standing in for it. Its decor is the
 * shell content holder ({@link DecorView}) and is attached to a
 * {@link ViewRootImpl} by the host driver, so androidx Activity code sees a
 * real attached decor (Intrinsics.checkNotNullExpressionValue on
 * window.decorView, fully-drawn reporting against it).
 */
public class Window {

    /**
     * AOSP Window.ID_ANDROID_CONTENT (Window.java line 270): the device
     * com.android.internal.R.id.content — the id android.R.id.content uses;
     * kept raw because the internal R class is hidden on the shell too.
     */
    public static final int ID_ANDROID_CONTENT = 16908290;

    /** AOSP Window.FEATURE_OPTIONS_PANEL (API 1). */
    public static final int FEATURE_OPTIONS_PANEL = 0;
    /** AOSP Window.FEATURE_NO_TITLE (API 1). */
    public static final int FEATURE_NO_TITLE = 1;
    /** AOSP Window.FEATURE_PROGRESS (API 1). */
    public static final int FEATURE_PROGRESS = 2;
    /** AOSP Window.FEATURE_LEFT_ICON (API 1). */
    public static final int FEATURE_LEFT_ICON = 3;
    /** AOSP Window.FEATURE_RIGHT_ICON (API 1). */
    public static final int FEATURE_RIGHT_ICON = 4;
    /** AOSP Window.FEATURE_INDETERMINATE_PROGRESS (API 1). */
    public static final int FEATURE_INDETERMINATE_PROGRESS = 5;
    /** AOSP Window.FEATURE_CONTEXT_MENU (API 1). */
    public static final int FEATURE_CONTEXT_MENU = 6;
    /** AOSP Window.FEATURE_CUSTOM_TITLE (API 1). */
    public static final int FEATURE_CUSTOM_TITLE = 7;
    /** AOSP Window.FEATURE_ACTION_BAR (API 11). */
    public static final int FEATURE_ACTION_BAR = 8;
    /** AOSP Window.FEATURE_ACTION_BAR_OVERLAY (API 11). */
    public static final int FEATURE_ACTION_BAR_OVERLAY = 9;
    /** AOSP Window.FEATURE_ACTION_MODE_OVERLAY (API 11). */
    public static final int FEATURE_ACTION_MODE_OVERLAY = 10;
    /** AOSP Window.FEATURE_SWIPE_TO_DISMISS (API 21). */
    public static final int FEATURE_SWIPE_TO_DISMISS = 11;
    /** AOSP Window.FEATURE_CONTENT_TRANSITIONS (API 21). */
    public static final int FEATURE_CONTENT_TRANSITIONS = 12;
    /** AOSP Window.FEATURE_ACTIVITY_TRANSITIONS (API 21). */
    public static final int FEATURE_ACTIVITY_TRANSITIONS = 13;

    /** AOSP Window.PROGRESS_* feature-int command and range constants. */
    public static final int PROGRESS_VISIBILITY_ON = -1;
    public static final int PROGRESS_VISIBILITY_OFF = -2;
    public static final int PROGRESS_INDETERMINATE_ON = -3;
    public static final int PROGRESS_INDETERMINATE_OFF = -4;
    public static final int PROGRESS_START = 0;
    public static final int PROGRESS_END = 10000;
    public static final int PROGRESS_SECONDARY_START = 20000;
    public static final int PROGRESS_SECONDARY_END = 30000;

    /**
     * AOSP Window.setFeatureInt: apply a feature-specific int. The shell's
     * flat decor has no title progress strip, so the feature commands are
     * accepted and ignored.
     */
    public void setFeatureInt(int featureId, int value) {
    }

    /** AOSP PhoneWindow.mFeatures: the bitmask of requested features. */
    private int mFeatures;

    /**
     * AOSP PhoneWindow.requestFeature: record the request and report it
     * honored. The shell decor is a flat content holder with no title bar,
     * action bar or progress strip, so the decoration features are already
     * satisfied; keeping the mask means {@code hasFeature}/{@code getFeatures}
     * answer exactly what the caller asked for, as on a device.
     */
    public boolean requestFeature(int featureId) {
        if (featureId < 0 || featureId > FEATURE_ACTIVITY_TRANSITIONS) {
            return false;
        }
        mFeatures |= 1 << featureId;
        return true;
    }

    /** AOSP Window.getFeatures: the bitmask of features requested so far. */
    public int getFeatures() {
        return mFeatures;
    }

    /** AOSP Window.hasFeature: whether {@code featureId} was requested. */
    public boolean hasFeature(int featureId) {
        return featureId >= 0 && featureId <= FEATURE_ACTIVITY_TRANSITIONS
                && (mFeatures & (1 << featureId)) != 0;
    }

    private final DecorView mDecor;

    /**
     * The device concrete PhoneWindow carries the activity context (AOSP
     * Activity.attach line 8969 `mWindow = new PhoneWindow(this, ...)`
     * supplies it); the shell mirrors it so the decor's view can seed its
     * resources from the context the way the device does. The decor is the
     * shell's flattened content holder ({@link DecorView}).
     */
    public Window(Context context) {
        mDecor = new DecorView(context, this);
        // AOSP PhoneWindow is hardware accelerated when the launched
        // ActivityInfo inherits the application's flag. The decor publishes
        // state_accelerated from this flag, so the platform
        // screen_background_selector picks the gradient used on a device.
        if ((context.getApplicationInfo().flags
                & ApplicationInfo.FLAG_HARDWARE_ACCELERATED) != 0) {
            getAttributes().flags |= WindowManager.LayoutParams
                    .FLAG_HARDWARE_ACCELERATED;
        }
        // AOSP PhoneWindow.generateLayout applies the theme's
        // android:windowBackground to the decor. The shell reads the same
        // theme value; a color resource becomes a ColorDrawable, so a
        // Material3 light window paints its background instead of leaving
        // the raster at the host's clear color. Unresolved platform
        // backgrounds retain the resource loader's logged warning.
        android.content.res.TypedArray a = context.obtainStyledAttributes(
                new int[] {ATTR_WINDOW_BACKGROUND, ATTR_WINDOW_IS_FLOATING});
        android.graphics.drawable.Drawable background;
        boolean floating;
        try {
            background = a.getDrawable(0);
            floating = a.getBoolean(1, false);
        } finally {
            a.recycle();
        }
        if (background != null) {
            mBackgroundDrawable = background;
            mDecor.setBackground(background);
        }
        // AOSP PhoneWindow.generateLayout (android-14.0.0_r1 lines
        // 2422-2427): floating windows wrap their content by default, dim
        // the windows behind them (backgroundDimEnabled defaults to
        // mIsFloating) and sit centered in the display.
        mIsFloating = floating;
        if (floating) {
            WindowManager.LayoutParams attrs = getAttributes();
            attrs.width = ViewGroup.LayoutParams.WRAP_CONTENT;
            attrs.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            attrs.flags |= WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            attrs.dimAmount = 0.5f;
            attrs.gravity = Gravity.CENTER;
        }
        configureTitleBar(context);
    }

    /** AOSP PhoneWindow.isFloating. */
    public boolean isFloating() {
        return mIsFloating;
    }

    /** Whether the theme declared android:windowIsFloating. */
    private boolean mIsFloating;

    /** {@code android.R.attr.windowBackground} (API 1). */
    private static final int ATTR_WINDOW_BACKGROUND = 0x01010054;
    private static final int ATTR_WINDOW_NO_TITLE = 0x01010056;
    private static final int ATTR_WINDOW_IS_FLOATING = 0x01010057;
    private static final int ATTR_WINDOW_TITLE_SIZE = 0x0101005a;
    private static final int ATTR_WINDOW_TITLE_STYLE = 0x0101005b;
    private static final int ATTR_WINDOW_TITLE_BACKGROUND_STYLE = 0x0101005c;
    private static final int ATTR_WINDOW_ACTION_BAR = 0x010102cd;
    private static final int ATTR_BACKGROUND = 0x010100d4;
    private static final int ATTR_TEXT_APPEARANCE = 0x01010034;
    private static final int ATTR_TEXT_SIZE = 0x01010095;
    private static final int ATTR_TEXT_STYLE = 0x01010097;
    private static final int ATTR_TEXT_COLOR = 0x01010098;
    private static final int ATTR_ACTION_BAR_STYLE = 0x010102ce;
    private static final int ATTR_ACTION_BAR_SIZE = 0x010102eb;
    private static final int ATTR_ACTION_OVERFLOW_BUTTON_STYLE = 0x010102f6;
    private static final int ATTR_HEIGHT = 0x01010155;
    private static final int ATTR_TITLE_TEXT_STYLE = 0x010102f8;
    private static final int ATTR_DISPLAY_OPTIONS = 0x010102d0;
    private static final int ATTR_PADDING_START = 0x010103b3;
    private static final int ATTR_PADDING_END = 0x010103b4;
    private static final int ATTR_MIN_WIDTH = 0x0101013f;
    private static final int ATTR_SRC = 0x01010119;
    private static final int DIMEN_ACTION_BAR_ICON_VERTICAL_PADDING = 0x01050022;
    private static final int ACTION_BAR_ICON_VERTICAL_PADDING_DP = 8;
    private static final int TITLE_BAR_DP = 25;

    private CharSequence mTitle;
    private Drawable mIcon;

    /** AOSP Window.setTitle: update the title drawn by the decor title bar. */
    public void setTitle(CharSequence title) {
        mTitle = title;
        mDecor.invalidate();
    }

    /** AOSP Window.getTitle. */
    public CharSequence getTitle() {
        return mTitle;
    }

    /** AOSP Window.setIcon: update the title bar icon. */
    public void setIcon(Drawable icon) {
        mIcon = icon;
        mDecor.invalidate();
    }

    /** The icon currently shown in the title bar, or null. */
    public Drawable getIcon() {
        return mIcon;
    }

    /**
     * Builds the window chrome requested by the active theme: a Holo action
     * bar when {@code windowActionBar} is set, otherwise the pre-Holo title
     * bar (unless the theme asks for no title). The classic Theme resolves
     * the framework title bar background and text appearance here.
     */
    private void configureTitleBar(Context context) {
        TypedArray a = context.obtainStyledAttributes(new int[] {
                ATTR_WINDOW_NO_TITLE, ATTR_WINDOW_ACTION_BAR,
                ATTR_WINDOW_TITLE_STYLE, ATTR_WINDOW_TITLE_BACKGROUND_STYLE,
                ATTR_WINDOW_TITLE_SIZE});
        boolean noTitle;
        boolean actionBar;
        int titleStyle;
        int backgroundStyle;
        int height;
        try {
            noTitle = a.getBoolean(0, false);
            actionBar = a.getBoolean(1, false);
            titleStyle = a.getResourceId(2, 0);
            backgroundStyle = a.getResourceId(3, 0);
            height = a.getDimensionPixelSize(4, 0);
        } finally {
            a.recycle();
        }
        if (actionBar) {
            // AOSP PhoneWindow with android:windowActionBar=true builds the
            // Holo ActionBar instead of the pre-Holo title strip.
            configureActionBar(context);
            return;
        }
        if (noTitle || titleStyle == 0) {
            return;
        }
        if (height <= 0) {
            float density = context.getResources().getDisplayMetrics().density;
            height = Math.max(1, Math.round(TITLE_BAR_DP * density));
        }
        Drawable background = titleBackground(context, backgroundStyle);
        Paint paint = titlePaint(context, titleStyle);
        mDecor.configureTitleBar(height, background, paint);
    }

    /**
     * Resolves the Holo action bar from the active theme, mirroring AOSP's
     * {@code ActionBarView} styling: {@code actionBarStyle} supplies the bar
     * height, background, title text style and display options, and the
     * theme's {@code actionOverflowButtonStyle} supplies the overflow icon
     * and its button width. Geometry follows {@code action_bar_home.xml}
     * (icon with vertical padding and an end margin) and
     * {@code action_menu_item_layout.xml} (icon centered in the button).
     */
    private void configureActionBar(Context context) {
        int actionBarStyle = styleAttribute(context, ATTR_ACTION_BAR_STYLE);
        if (actionBarStyle == 0) {
            return;
        }
        TypedArray a = context.obtainStyledAttributes(actionBarStyle,
                new int[] {ATTR_BACKGROUND, ATTR_HEIGHT, ATTR_TITLE_TEXT_STYLE,
                        ATTR_DISPLAY_OPTIONS, ATTR_PADDING_START,
                        ATTR_PADDING_END});
        Drawable background;
        int height;
        int titleTextStyle;
        int displayOptions;
        int paddingStart;
        int paddingEnd;
        try {
            background = a.getDrawable(0);
            height = a.getLayoutDimension(1, 0);
            titleTextStyle = a.getResourceId(2, 0);
            displayOptions = a.getInt(3, 0);
            paddingStart = a.getDimensionPixelSize(4, 0);
            paddingEnd = a.getDimensionPixelSize(5, 0);
        } finally {
            a.recycle();
        }
        if (height <= 0) {
            TypedArray size = context.obtainStyledAttributes(
                    new int[] {ATTR_ACTION_BAR_SIZE});
            try {
                height = size.getDimensionPixelSize(0, 0);
            } finally {
                size.recycle();
            }
        }
        Paint paint = titleTextStyle == 0 ? null
                : titlePaint(context, titleTextStyle);
        int overflowStyle = styleAttribute(context,
                ATTR_ACTION_OVERFLOW_BUTTON_STYLE);
        Drawable overflowIcon = null;
        int overflowWidth = 0;
        if (overflowStyle != 0) {
            TypedArray b = context.obtainStyledAttributes(overflowStyle,
                    new int[] {ATTR_SRC, ATTR_MIN_WIDTH, ATTR_PADDING_START,
                            ATTR_PADDING_END});
            try {
                overflowIcon = b.getDrawable(0);
                int minWidth = b.getDimensionPixelSize(1, 0);
                int iconWidth = overflowIcon == null ? 0
                        : overflowIcon.getIntrinsicWidth();
                overflowWidth = Math.max(minWidth, iconWidth
                        + b.getDimensionPixelSize(2, 0)
                        + b.getDimensionPixelSize(3, 0));
            } finally {
                b.recycle();
            }
        }
        mDecor.configureActionBar(new DecorView.ActionBarConfig(height,
                background, paint, displayOptions, overflowIcon, overflowWidth,
                paddingStart, paddingEnd, actionBarIconVerticalPadding(context)));
    }

    private static int styleAttribute(Context context, int attrId) {
        TypedArray a = context.obtainStyledAttributes(new int[] {attrId});
        try {
            return a.getResourceId(0, 0);
        } finally {
            a.recycle();
        }
    }

    private static int actionBarIconVerticalPadding(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        int fallback = Math.round(ACTION_BAR_ICON_VERTICAL_PADDING_DP * density);
        try {
            return context.getResources().getDimensionPixelSize(
                    DIMEN_ACTION_BAR_ICON_VERTICAL_PADDING);
        } catch (RuntimeException unavailable) {
            // Framework-only tests have no dimen table; use the AOSP default.
            return fallback;
        }
    }

    private static Drawable titleBackground(Context context,
            int backgroundStyle) {
        if (backgroundStyle == 0) {
            return null;
        }
        TypedArray a = context.obtainStyledAttributes(backgroundStyle,
                new int[] {ATTR_BACKGROUND});
        try {
            return a.getDrawable(0);
        } finally {
            a.recycle();
        }
    }

    private static Paint titlePaint(Context context, int titleStyle) {
        int[] attrs = {ATTR_TEXT_APPEARANCE, ATTR_TEXT_SIZE, ATTR_TEXT_STYLE,
                ATTR_TEXT_COLOR};
        int appearance = 0;
        float size = -1;
        int style = Typeface.NORMAL;
        int color = 0xffffffff;
        TypedArray a = context.obtainStyledAttributes(titleStyle, attrs);
        try {
            appearance = a.getResourceId(0, 0);
            size = a.getDimensionPixelSize(1, -1);
            style = a.getInt(2, style);
            color = a.getColor(3, color);
        } finally {
            a.recycle();
        }
        if (appearance != 0) {
            TypedArray b = context.obtainStyledAttributes(appearance, attrs);
            try {
                if (size <= 0) {
                    size = b.getDimensionPixelSize(1, -1);
                }
                style = b.getInt(2, style);
                color = b.getColor(3, color);
            } finally {
                b.recycle();
            }
        }
        if (size <= 0) {
            size = 14f * context.getResources().getDisplayMetrics().density;
        }
        Paint paint = new Paint();
        paint.setAntiAlias(true);
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, style));
        return paint;
    }

    /** AOSP Window.getDecorView(). */
    public View getDecorView() {
        return mDecor;
    }

    /**
     * AOSP PhoneWindow.getCurrentFocus(): the focused view inside the decor
     * hierarchy ({@code getDecorView().findFocus()}), or null when the decor
     * holds no focus. Dialogs and activity panels ask this to clear focus
     * before showing their own content.
     */
    public View getCurrentFocus() {
        return mDecor == null ? null : mDecor.findFocus();
    }

    /** AOSP PhoneWindow.getLayoutInflater: the window context's inflater. */
    public LayoutInflater getLayoutInflater() {
        return LayoutInflater.from(mDecor.getContext());
    }

    /**
     * AOSP {@code Window.findViewById} is abstract; PhoneWindow delegates to
     * {@code getDecorView().findViewById(id)}, which is the flow the shell
     * keeps on its flattened decor.
     */
    public <T extends View> T findViewById(int id) {
        return mDecor.findViewById(id);
    }

    /**
     * AOSP {@code Window.Callback}: the interface the window hands input and
     * lifecycle events to. An activity implements it (AOSP
     * {@code Activity implements Window.Callback}) and AppCompat wraps it to
     * intercept menu/action-mode traffic, so the full method set must be
     * declared even where the shell's bodies are inert.
     */
    public interface Callback {

        boolean dispatchKeyEvent(KeyEvent event);

        boolean dispatchKeyShortcutEvent(KeyEvent event);

        boolean dispatchTouchEvent(MotionEvent event);

        boolean dispatchTrackballEvent(MotionEvent event);

        boolean dispatchGenericMotionEvent(MotionEvent event);

        boolean dispatchPopulateAccessibilityEvent(
                android.view.accessibility.AccessibilityEvent event);

        View onCreatePanelView(int featureId);

        boolean onCreatePanelMenu(int featureId, Menu menu);

        boolean onPreparePanel(int featureId, View view, Menu menu);

        boolean onMenuOpened(int featureId, Menu menu);

        boolean onMenuItemSelected(int featureId, MenuItem item);

        void onWindowAttributesChanged(WindowManager.LayoutParams attrs);

        void onContentChanged();

        void onWindowFocusChanged(boolean hasFocus);

        void onAttachedToWindow();

        void onDetachedFromWindow();

        void onPanelClosed(int featureId, Menu menu);

        boolean onSearchRequested();

        boolean onSearchRequested(SearchEvent searchEvent);

        ActionMode onWindowStartingActionMode(ActionMode.Callback callback);

        ActionMode onWindowStartingActionMode(ActionMode.Callback callback, int type);

        void onActionModeStarted(ActionMode mode);

        void onActionModeFinished(ActionMode mode);

        default void onPointerCaptureChanged(boolean hasCapture) {
        }
    }

    /** AOSP Window.setCallback: the window's event target. */
    public void setCallback(Callback callback) {
        mCallback = callback;
    }

    /** AOSP Window.getCallback. */
    public final Callback getCallback() {
        return mCallback;
    }

    private Callback mCallback;

    /**
     * AOSP Window.setBackgroundDrawable stores the decor background; the
     * shell's decor draws it once the graphics layer paints view backgrounds.
     */
    public void setBackgroundDrawable(Drawable drawable) {
        mBackgroundDrawable = drawable;
        mDecor.setBackground(drawable);
    }

    /** The background set through {@link #setBackgroundDrawable}. */
    public Drawable getBackgroundDrawable() {
        return mBackgroundDrawable;
    }

    private Drawable mBackgroundDrawable;

    /**
     * AOSP Window.superDispatchKeyEvent: bypass the decor's window-callback
     * hand-off and dispatch directly into its view tree, avoiding recursion
     * through Activity.dispatchKeyEvent.
     */
    public boolean superDispatchKeyEvent(KeyEvent event) {
        return ((DecorView) mDecor).superDispatchKeyEvent(event);
    }

    /**
     * AOSP Window.superDispatchTouchEvent: bypass the decor's window-callback
     * hand-off and dispatch directly into its view tree, avoiding recursion
     * through Activity.dispatchTouchEvent.
     */
    public boolean superDispatchTouchEvent(MotionEvent event) {
        return ((DecorView) mDecor).superDispatchTouchEvent(event);
    }

    /** AOSP Window.superDispatchTrackballEvent (false: inert). */
    public boolean superDispatchTrackballEvent(MotionEvent event) {
        return false;
    }

    /** AOSP Window.superDispatchGenericMotionEvent (false: inert). */
    public boolean superDispatchGenericMotionEvent(MotionEvent event) {
        return false;
    }

    /**
     * AOSP Window.peekDecorView(): the decor if it already exists, else null.
     * The shell creates the decor in its constructor, so it always exists;
     * androidx (e.g. EdgeToEdge) calls this on pause/stop and must not hit a
     * NoSuchMethodError.
     */
    public View peekDecorView() {
        return mDecor;
    }

    /**
     * AOSP Window.setContentView(View, ...) is abstract (line 1803;
     * PhoneWindow.setContentView(View, params) at
     * com/android/internal/policy/PhoneWindow.java lines 558-586 removes
     * previous content and adds the new child). The shell keeps that
     * replace-one-content-child flow on the flattened decor (transition
     * scenes, insets-Appling and the Callback.onContentChanged dispatch
     * trail until those layers land).
     */
    public void setContentView(View view, ViewGroup.LayoutParams params) {
        if (mDecor.getChildCount() > 0) {
            mDecor.removeAllViews();
        }
        mDecor.addView(view, params);
        if (mCallback != null) {
            mCallback.onContentChanged();
        }
    }

    /**
     * AOSP PhoneWindow.setContentView(int): inflates the layout directly into
     * the window's content parent (attachToRoot), so the root element's
     * android:layout_width and android:layout_height become its
     * LayoutParams. A floating dialog layout with a fixed 150dp root sizes
     * its wrap_content window; replacing the params with MATCH_PARENT would
     * make the window wrap the text instead.
     */
    public void setContentView(int layoutResID) {
        if (mDecor.getChildCount() > 0) {
            mDecor.removeAllViews();
        }
        getLayoutInflater().inflate(layoutResID, mDecor, true);
        if (mCallback != null) {
            mCallback.onContentChanged();
        }
    }

    /**
     * AOSP Window.setContentView(View) is abstract (line 1782;
     * PhoneWindow.setContentView(View) at line 553-555 wraps it into
     * setContentView(view, new LayoutParams(MATCH_PARENT, MATCH_PARENT))).
     */
    public void setContentView(View view) {
        setContentView(view, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** AOSP core/java/android/view/Window.java lines 1568-1569: an inert
     * deprecated body (insets handling rides the insets controller, not
     * this flag; desktop shell has no system-bar insets yet). */
    public void setDecorFitsSystemWindows(boolean arg0) {
    }

    /**
     * AOSP Window.setStatusBarColor stores the chrome color; the desktop
     * shell has no system status bar, so the recorded color has no visual
     * channel but reads back exactly as written (PhoneWindow's field).
     */
    public void setStatusBarColor(int arg0) {
        mStatusBarColor = arg0;
    }

    /** AOSP Window.getStatusBarColor: the recorded chrome color. */
    public int getStatusBarColor() {
        return mStatusBarColor;
    }

    /**
     * AOSP Window.setNavigationBarColor stores the chrome color; the desktop
     * shell has no system navigation bar, so the recorded color has no
     * visual channel but reads back exactly as written.
     */
    public void setNavigationBarColor(int arg0) {
        mNavigationBarColor = arg0;
    }

    /** AOSP Window.getNavigationBarColor: the recorded chrome color. */
    public int getNavigationBarColor() {
        return mNavigationBarColor;
    }

    /**
     * AOSP Window.setStatusBarContrastEnforced stores the flag for system-bar
     * chrome; the desktop shell has no status bar to enforce contrast on.
     */
    public void setStatusBarContrastEnforced(boolean arg0) {
        mStatusBarContrastEnforced = arg0;
    }

    /** AOSP Window.getStatusBarContrastEnforced. */
    public boolean getStatusBarContrastEnforced() {
        return mStatusBarContrastEnforced;
    }

    /**
     * AOSP Window.setNavigationBarContrastEnforced stores the flag;
     * the desktop shell has no navigation bar to enforce contrast on.
     */
    public void setNavigationBarContrastEnforced(boolean arg0) {
        mNavigationBarContrastEnforced = arg0;
    }

    /** AOSP Window.getNavigationBarContrastEnforced. */
    public boolean getNavigationBarContrastEnforced() {
        return mNavigationBarContrastEnforced;
    }

    private int mStatusBarColor;
    private int mNavigationBarColor;
    private boolean mStatusBarContrastEnforced;
    private boolean mNavigationBarContrastEnforced;

    /**
     * AOSP Window.getAttributes (line 1597, final, returns mAttributes);
     * the shell owns one LayoutParams per window so guest writes — e.g.
     * androidx adjustLayoutInDisplayCutoutMode's layoutInDisplayCutoutMode
     * store — land on window-scoped state.
     */
    public WindowManager.LayoutParams getAttributes() {
        if (mAttributes == null) {
            mAttributes = new WindowManager.LayoutParams();
        }
        return mAttributes;
    }

    private WindowManager.LayoutParams mAttributes;

    /** AOSP Window.setDimAmount: update and publish the scrim opacity. */
    public void setDimAmount(float amount) {
        WindowManager.LayoutParams attrs = getAttributes();
        attrs.dimAmount = amount;
        if (mCallback != null) {
            mCallback.onWindowAttributesChanged(attrs);
        }
    }

    /** AOSP Window.setLayout: update this window and notify its callback. */
    public void setLayout(int width, int height) {
        WindowManager.LayoutParams attrs = getAttributes();
        attrs.width = width;
        attrs.height = height;
        if (mCallback != null) {
            mCallback.onWindowAttributesChanged(attrs);
        }
    }

    /** AOSP Window.setGravity: update placement and notify the callback. */
    public void setGravity(int gravity) {
        WindowManager.LayoutParams attrs = getAttributes();
        attrs.gravity = gravity;
        if (mCallback != null) {
            mCallback.onWindowAttributesChanged(attrs);
        }
    }

    /**
     * AOSP Window.setWindowAnimations: store the animation style resource on
     * this window's attributes and publish the change. Dialogs use it for
     * their fade-in/out style; the desktop shell does not animate window
     * transitions, but the attribute must round-trip like on a device.
     */
    public void setWindowAnimations(int resId) {
        WindowManager.LayoutParams attrs = getAttributes();
        attrs.windowAnimations = resId;
        if (mCallback != null) {
            mCallback.onWindowAttributesChanged(attrs);
        }
    }

    /**
     * AOSP Activity.getWindowManager resolves the manager belonging to this
     * window. The shell keeps the manager beside the decor so application
     * panels added by Compose share the activity's attachment and z-order.
     */
    public WindowManager getWindowManager() {
        if (mWindowManager == null) {
            mWindowManager = new WindowManagerImpl(this);
        }
        return mWindowManager;
    }

    private WindowManager mWindowManager;

    /** AOSP Window.setFormat: record the pixel format on the window attrs. */
    public void setFormat(int format) {
        WindowManager.LayoutParams attrs = getAttributes();
        attrs.format = format;
        if (mCallback != null) {
            mCallback.onWindowAttributesChanged(attrs);
        }
    }

    /** AOSP Window.addFlags: setFlags(flags, flags). */
    public void addFlags(int flags) {
        setFlags(flags, flags);
    }

    /** AOSP Window.clearFlags: setFlags(0, flags). */
    public void clearFlags(int flags) {
        setFlags(0, flags);
    }

    /**
     * AOSP Window.setFlags: replace the masked bits of the window's own
     * LayoutParams. The shell keeps those attributes on the window, so
     * edge-to-edge and layout flags guest code sets here are readable by
     * {@link #getAttributes()} exactly like the platform.
     */
    public void setFlags(int flags, int mask) {
        WindowManager.LayoutParams attrs = getAttributes();
        attrs.flags = (attrs.flags & ~mask) | (flags & mask);
    }

    /**
     * AOSP Window.getInsetsController (line 2995-2997) — the base Window
     * answers null and PhoneWindow overrides with the real
     * android.view.InsetsController; the shell specifically stands in the
     * PhoneWindow duty and answers one lazily-owned shell
     * {@link InsetsController} per window (non-null: androidx
     * EdgeToEdge flows bind it and dispatch appearance flags through it).
     */
    public WindowInsetsController getInsetsController() {
        if (mInsetsController == null) {
            mInsetsController = new InsetsController();
        }
        return mInsetsController;
    }

    private WindowInsetsController mInsetsController;

    /**
     * AOSP Window.OnFrameMetricsAvailableListener: frame-timing callbacks.
     * The host render loop does not report per-frame metrics yet, so
     * registration is inert (Sentry's ActivityFramesTracker subscribes on
     * init and simply never receives samples).
     */
    public interface OnFrameMetricsAvailableListener {
        void onFrameMetricsAvailable(Window window, FrameMetrics frameMetrics,
                int dropCount);
    }

    /** AOSP Window.addOnFrameMetricsAvailableListener: inert registration. */
    public void addOnFrameMetricsAvailableListener(
            OnFrameMetricsAvailableListener listener) {
    }

    /** AOSP Window.removeOnFrameMetricsAvailableListener: inert removal. */
    public void removeOnFrameMetricsAvailableListener(
            OnFrameMetricsAvailableListener listener) {
    }
}
