package android.view;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.StateSet;

/**
 * Tartine: shell decor view. The device decor belongs to PhoneWindow
 * (AOSP com/android/internal/policy/PhoneWindow.java — a ViewGroup wrapping
 * the content container, which itself carries
 * {@link Window#ID_ANDROID_CONTENT android.R.id.content}); the shell
 * flattens both into one ViewGroup — the window's content holder. It wears
 * the android.R.id.content id so the device lookup pattern keeps working:
 * androidx setContent probes
 * {@code decor.findViewById(R.id.content).getChildAt(0)} for a prior
 * ComposeView, and a fresh shell window answers no children — the same
 * settle-the-new-content behavior a fresh device window shows.
 */
public class DecorView extends ViewGroup {

    /**
     * The device PhoneWindow.buildDecor seeds the decor-level container
     * hierarchy; the shell seeds context resources through the View ctor
     * and assumes the content id (Window.ID_ANDROID_CONTENT).
     */
    public DecorView(Context context) {
        this(context, null);
    }

    DecorView(Context context, Window window) {
        super(context);
        mWindow = window;
        setId(WINDOW_CONTENT_ID);
    }

    private final Window mWindow;
    private int mTitleBarHeight;
    private Drawable mTitleBarBackground;
    private Paint mTitlePaint;
    private ActionBarConfig mActionBar;
    private boolean mOverflowPressed;

    /** AOSP ActionBar.DISPLAY_* bits used by the shell chrome. */
    private static final int DISPLAY_SHOW_HOME = 0x2;
    private static final int DISPLAY_HOME_AS_UP = 0x4;
    private static final int DISPLAY_SHOW_TITLE = 0x8;
    private static final int ACTION_BAR_ICON_MARGIN_END_DP = 8;

    /** The themed Holo action bar, resolved once by the owning window. */
    static final class ActionBarConfig {
        final int height;
        final Drawable background;
        final Paint titlePaint;
        final int displayOptions;
        final Drawable overflowIcon;
        final int overflowWidth;
        final int paddingStart;
        final int paddingEnd;
        final int iconVerticalPadding;

        ActionBarConfig(int height, Drawable background, Paint titlePaint,
                int displayOptions, Drawable overflowIcon, int overflowWidth,
                int paddingStart, int paddingEnd, int iconVerticalPadding) {
            this.height = height;
            this.background = background;
            this.titlePaint = titlePaint;
            this.displayOptions = displayOptions;
            this.overflowIcon = overflowIcon;
            this.overflowWidth = overflowWidth;
            this.paddingStart = paddingStart;
            this.paddingEnd = paddingEnd;
            this.iconVerticalPadding = iconVerticalPadding;
        }
    }

    /** Installs the Holo action bar resolved from the window theme. */
    void configureActionBar(ActionBarConfig config) {
        mActionBar = config;
        requestLayout();
        invalidate();
    }

    /**
     * The Holo action bar shows for a window whose theme enabled
     * windowActionBar, unless the activity explicitly asked for no title.
     */
    boolean isActionBarVisible() {
        return mActionBar != null && mActionBar.height > 0 && mWindow != null
                && !mWindow.hasFeature(Window.FEATURE_NO_TITLE);
    }

    private int chromeHeight() {
        return isActionBarVisible() ? mActionBar.height : titleBarHeight();
    }

    /**
     * AOSP View.onCreateDrawableState also publishes state_accelerated for a
     * hardware-accelerated attachment. The decor is where the platform
     * window-background selector reads it: screen_background_selector_dark
     * uses flat black only without acceleration and the Holo gradient with
     * it, exactly as on a device.
     */
    @Override
    protected int[] onCreateDrawableState(int extraSpace) {
        if (mWindow == null || (mWindow.getAttributes().flags
                & WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED) == 0) {
            return super.onCreateDrawableState(extraSpace);
        }
        int[] state = super.onCreateDrawableState(extraSpace + 1);
        state[state.length - extraSpace - 1] = StateSet.STATE_ACCELERATED;
        return state;
    }

    /** Installs the pre-Holo title bar resolved from the window theme. */
    void configureTitleBar(int height, Drawable background, Paint paint) {
        mTitleBarHeight = height;
        mTitleBarBackground = background;
        mTitlePaint = paint;
        requestLayout();
        invalidate();
    }

    /**
     * The title bar shows for the classic decor (no FEATURE_NO_TITLE and no
     * action-bar request) once a theme supplied a height. Holo/Material
     * windows never install one, so their decor keeps the full frame.
     */
    boolean isTitleBarVisible() {
        return mTitleBarHeight > 0 && mWindow != null
                && !mWindow.hasFeature(Window.FEATURE_NO_TITLE)
                && !mWindow.hasFeature(Window.FEATURE_ACTION_BAR);
    }

    private int titleBarHeight() {
        return isTitleBarVisible() ? mTitleBarHeight : 0;
    }

    /**
     * AOSP DecorView.dispatchKeyEvent: offer the event to the window callback,
     * then to the view hierarchy. Application panels are separate windows on
     * a device; because the desktop shell overlays them in this decor, the
     * top-most panel gets the same first chance before its owner activity.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        for (int i = getChildCount() - 1; i >= 0; i--) {
            View child = getChildAt(i);
            if (child instanceof DecorView && child.getVisibility() == VISIBLE
                    && child.getLayoutParams() instanceof WindowManager.LayoutParams
                    && child.dispatchKeyEvent(event)) {
                return true;
            }
        }
        Window.Callback callback = mWindow == null ? null : mWindow.getCallback();
        return callback != null && callback.dispatchKeyEvent(event)
                || superDispatchKeyEvent(event);
    }

    /** AOSP DecorView.superDispatchKeyEvent: direct view-tree dispatch. */
    final boolean superDispatchKeyEvent(KeyEvent event) {
        return super.dispatchKeyEvent(event);
    }

    /**
     * AOSP DecorView.dispatchTouchEvent: the window callback gets the event
     * first (Activity.dispatchTouchEvent), which comes back through
     * Window.superDispatchTouchEvent for the view hierarchy. An unhandled
     * touch then reaches the callback's own onTouchEvent.
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        Window.Callback callback = mWindow == null ? null : mWindow.getCallback();
        return callback != null && callback.dispatchTouchEvent(event)
                || superDispatchTouchEvent(event);
    }

    /** AOSP DecorView.superDispatchTouchEvent: direct view-tree dispatch. */
    final boolean superDispatchTouchEvent(MotionEvent event) {
        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mActionBar != null && isActionBarVisible()
                && isInOverflowSlot(event)) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    mOverflowPressed = true;
                    return true;
                case MotionEvent.ACTION_UP:
                    if (mOverflowPressed) {
                        mOverflowPressed = false;
                        Window.Callback callback = mWindow == null ? null
                                : mWindow.getCallback();
                        if (callback instanceof Activity) {
                            ((Activity) callback).openOptionsMenu();
                        }
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    mOverflowPressed = false;
                    return true;
                default:
                    return mOverflowPressed;
            }
        }
        return super.onTouchEvent(event);
    }

    private boolean isInOverflowSlot(MotionEvent event) {
        if (mActionBar == null || mActionBar.overflowIcon == null
                || mActionBar.overflowWidth <= 0) {
            return false;
        }
        int height = Math.min(mActionBar.height, getHeight());
        if (event.getY() < 0 || event.getY() > height) {
            return false;
        }
        int left = getWidth() - mActionBar.paddingEnd
                - mActionBar.overflowWidth;
        return event.getX() >= left
                && event.getX() <= left + mActionBar.overflowWidth;
    }

    /**
     * FrameLayout-shaped decor measure: measure every visible child against
     * the incoming specs, then resolve the decor's own size (EXACTLY wins,
     * AT_MOST clamps to the largest child, UNSPECIFIED uses the child).
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int maxWidth = 0;
        int maxHeight = 0;
        int chrome = chromeHeight();
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) {
                continue;
            }
            int childHeightSpec = heightMeasureSpec;
            if (chrome > 0
                    && !(child.getLayoutParams()
                            instanceof WindowManager.LayoutParams)
                    && MeasureSpec.getMode(heightMeasureSpec)
                            != MeasureSpec.UNSPECIFIED) {
                int size = Math.max(0, MeasureSpec.getSize(heightMeasureSpec)
                        - chrome);
                childHeightSpec = MeasureSpec.makeMeasureSpec(size,
                        MeasureSpec.getMode(heightMeasureSpec));
            }
            measureChild(child, widthMeasureSpec, childHeightSpec);
            maxWidth = Math.max(maxWidth,
                    child.getMeasuredWidth() + mPaddingLeft + mPaddingRight);
            maxHeight = Math.max(maxHeight,
                    child.getMeasuredHeight() + chrome
                    + mPaddingTop + mPaddingBottom);
        }
        setMeasuredDimension(
                resolveSizeAndState(maxWidth, widthMeasureSpec, 0),
                resolveSizeAndState(maxHeight, heightMeasureSpec, 0));
    }

    /**
     * Content fills the frame. Application panels added through the window
     * manager retain their window gravity and x/y offsets instead, matching
     * the separately positioned windows they replace in the desktop shell.
     */
    @Override
    protected void onLayout(boolean changed, int left, int top, int right,
            int bottom) {
        int chrome = chromeHeight();
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) {
                continue;
            }
            int width = child.getMeasuredWidth();
            int height = child.getMeasuredHeight();
            if (child.getLayoutParams()
                    instanceof WindowManager.LayoutParams params) {
                Rect container = new Rect(mPaddingLeft, mPaddingTop,
                        right - left - mPaddingRight,
                        bottom - top - mPaddingBottom);
                Rect position = new Rect();
                int gravity = params.gravity == Gravity.NO_GRAVITY
                        ? Gravity.TOP | Gravity.START : params.gravity;
                Gravity.apply(gravity, width, height, container, position,
                        getLayoutDirection(), params.x, params.y);
                child.layout(position.left, position.top, position.right,
                        position.bottom);
            } else {
                int childTop = mPaddingTop + chrome;
                child.layout(mPaddingLeft, childTop, mPaddingLeft + width,
                        childTop + height);
            }
        }
    }

    /**
     * Draws the Holo action bar: its nine-patch background, the home icon
     * laid out like {@code ActionBarView.HomeView} (fit inside the bar height
     * minus the icon vertical padding, with an end margin), the centered
     * title in the action-bar title text appearance, and the overflow icon
     * centered in its action-button slot at the end of the bar.
     */
    private void drawActionBar(Canvas canvas) {
        ActionBarConfig config = mActionBar;
        int height = Math.min(config.height, getHeight());
        if (height <= 0) {
            return;
        }
        if (config.background != null) {
            config.background.setBounds(0, 0, getWidth(), height);
            config.background.draw(canvas);
        }
        float density = getContext().getResources()
                .getDisplayMetrics().density;
        int x = config.paddingStart;
        int contentRight = getWidth() - config.paddingEnd;
        if (config.overflowIcon != null && config.overflowWidth > 0) {
            contentRight = Math.max(0, contentRight - config.overflowWidth);
        }
        boolean showHome = (config.displayOptions & (DISPLAY_SHOW_HOME
                | DISPLAY_HOME_AS_UP)) != 0;
        boolean showIcon = (config.displayOptions & DISPLAY_SHOW_HOME) != 0;
        if (showHome) {
            int iconMarginEnd = Math.max(0,
                    Math.round(ACTION_BAR_ICON_MARGIN_END_DP * density));
            int iconWidth = 0;
            int iconHeight = 0;
            Drawable icon = showIcon ? mWindow.getIcon() : null;
            if (icon != null) {
                int intrinsicWidth = icon.getIntrinsicWidth();
                int intrinsicHeight = icon.getIntrinsicHeight();
                int available = height - 2 * config.iconVerticalPadding;
                if (intrinsicWidth > 0 && intrinsicHeight > 0
                        && available > 0) {
                    // ImageView with adjustViewBounds/FIT_CENTER shrinks the
                    // drawable to the available height but never upscales it.
                    float scale = Math.min(1.0f,
                            available / (float) intrinsicHeight);
                    iconWidth = Math.max(1, Math.round(intrinsicWidth * scale));
                    iconHeight = Math.max(1,
                            Math.round(intrinsicHeight * scale));
                }
            }
            int homeWidth = iconWidth + iconMarginEnd;
            if (iconWidth > 0) {
                int homeCenter = homeWidth / 2;
                int delta = Math.max(0, homeCenter - iconWidth / 2);
                int left = x + delta;
                int top = Math.max(config.iconVerticalPadding,
                        (height - iconHeight) / 2);
                icon.setBounds(left, top, left + iconWidth, top + iconHeight);
                icon.draw(canvas);
            }
            x += homeWidth;
        }
        CharSequence title = mWindow.getTitle();
        if ((config.displayOptions & DISPLAY_SHOW_TITLE) != 0 && title != null
                && title.length() > 0 && config.titlePaint != null) {
            Paint.FontMetrics metrics = config.titlePaint.getFontMetrics();
            float baseline = height / 2f
                    - (metrics.ascent + metrics.descent) / 2f;
            canvas.save();
            canvas.clipRect(x, 0, Math.max(x, contentRight), height);
            canvas.drawText(title.toString(), x, baseline, config.titlePaint);
            canvas.restore();
        }
        if (config.overflowIcon != null && config.overflowWidth > 0) {
            int intrinsicWidth = config.overflowIcon.getIntrinsicWidth();
            int intrinsicHeight = config.overflowIcon.getIntrinsicHeight();
            if (intrinsicWidth > 0 && intrinsicHeight > 0) {
                int buttonLeft = getWidth() - config.paddingEnd
                        - config.overflowWidth;
                int left = buttonLeft
                        + (config.overflowWidth - intrinsicWidth) / 2;
                int top = (height - intrinsicHeight) / 2;
                config.overflowIcon.setBounds(left, top,
                        left + intrinsicWidth, top + intrinsicHeight);
                config.overflowIcon.draw(canvas);
            }
        }
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams params) {
        // Application panels (dialogs, popups) carry their window gravity,
        // offsets, dim and size in WindowManager.LayoutParams; the decor
        // keeps that family instead of converting it to FrameLayout params.
        return params instanceof WindowManager.LayoutParams
                || super.checkLayoutParams(params);
    }

    @Override
    public ViewGroup.LayoutParams generateLayoutParams(AttributeSet attrs) {
        // AOSP DecorView is a FrameLayout: inflating with the decor as root
        // turns the root element's android:layout_width/height into layout
        // params. A dialog layout's fixed 150dp root must size its
        // wrap_content window rather than collapse to wrap_content.
        return new ViewGroup.LayoutParams(getContext(), attrs);
    }

    @Override
    protected ViewGroup.LayoutParams generateLayoutParams(
            ViewGroup.LayoutParams params) {
        if (params instanceof WindowManager.LayoutParams) {
            return params;
        }
        return super.generateLayoutParams(params);
    }

    /** Draws the classic title strip: themed background, icon and title. */
    private void drawTitleBar(Canvas canvas) {
        if (!isTitleBarVisible()) {
            return;
        }
        int height = Math.min(mTitleBarHeight, getHeight());
        if (height <= 0) {
            return;
        }
        if (mTitleBarBackground != null) {
            mTitleBarBackground.setBounds(0, 0, getWidth(), height);
            mTitleBarBackground.draw(canvas);
        }
        float density = getContext().getResources()
                .getDisplayMetrics().density;
        int pad = Math.max(2, Math.round(4 * density));
        int iconSize = Math.max(0, height - 2 * Math.max(1, Math.round(2 * density)));
        int x = pad;
        Drawable icon = mWindow.getIcon();
        if (icon != null && iconSize > 0) {
            int iconTop = (height - iconSize) / 2;
            icon.setBounds(x, iconTop, x + iconSize, iconTop + iconSize);
            icon.draw(canvas);
            x += iconSize + pad;
        }
        CharSequence title = mWindow.getTitle();
        if (title == null || title.length() == 0 || mTitlePaint == null) {
            return;
        }
        Paint.FontMetrics metrics = mTitlePaint.getFontMetrics();
        float baseline = height / 2f - (metrics.ascent + metrics.descent) / 2f;
        int right = Math.max(x, getWidth() - pad);
        canvas.save();
        canvas.clipRect(x, 0, right, height);
        canvas.drawText(title.toString(), x, baseline, mTitlePaint);
        canvas.restore();
    }

    /**
     * Window dim belongs between the application content and the dialog/panel
     * that requested it. The shell has no separate window surfaces, so draw
     * the scrim at the same z-order boundary inside the shared decor.
     */
    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (isActionBarVisible()) {
            drawActionBar(canvas);
        } else {
            drawTitleBar(canvas);
        }
        final int count = getChildCount();
        final long drawingTime = getDrawingTime();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() != VISIBLE) {
                continue;
            }
            if (child.getLayoutParams() instanceof WindowManager.LayoutParams params
                    && (params.flags & WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0) {
                float amount = Math.max(0.0f, Math.min(1.0f, params.dimAmount));
                int alpha = Math.round(amount * 255.0f);
                if (alpha != 0) {
                    canvas.drawColor(alpha << 24);
                }
            }
            drawChild(canvas, child, drawingTime);
        }
    }

    /**
     * AOSP Window.ID_ANDROID_CONTENT (Window.java line 270 —
     * com.android.internal.R.id.content, the android.R.id.content int the
     * guests probe); inlined because the hidden internal R class does not
     * port.
     */
    public static final int WINDOW_CONTENT_ID = 16908290;
}
