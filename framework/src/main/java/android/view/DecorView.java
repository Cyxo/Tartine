package android.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;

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
     * FrameLayout-shaped decor measure: measure every visible child against
     * the incoming specs, then resolve the decor's own size (EXACTLY wins,
     * AT_MOST clamps to the largest child, UNSPECIFIED uses the child).
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int maxWidth = 0;
        int maxHeight = 0;
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) {
                continue;
            }
            measureChild(child, widthMeasureSpec, heightMeasureSpec);
            maxWidth = Math.max(maxWidth,
                    child.getMeasuredWidth() + mPaddingLeft + mPaddingRight);
            maxHeight = Math.max(maxHeight,
                    child.getMeasuredHeight() + mPaddingTop + mPaddingBottom);
        }
        int width = View.MeasureSpec.getMode(widthMeasureSpec)
                == View.MeasureSpec.MODE_EXACTLY
                        ? View.MeasureSpec.getSize(widthMeasureSpec)
                        : Math.max(maxWidth,
                                View.MeasureSpec.getSize(widthMeasureSpec));
        int height = View.MeasureSpec.getMode(heightMeasureSpec)
                == View.MeasureSpec.MODE_EXACTLY
                        ? View.MeasureSpec.getSize(heightMeasureSpec)
                        : Math.max(maxHeight,
                                View.MeasureSpec.getSize(heightMeasureSpec));
        setMeasuredDimension(width, height);
    }

    /**
     * Content fills the frame. Application panels added through the window
     * manager retain their window gravity and x/y offsets instead, matching
     * the separately positioned windows they replace in the desktop shell.
     */
    @Override
    protected void onLayout(boolean changed, int left, int top, int right,
            int bottom) {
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
                child.layout(mPaddingLeft, mPaddingTop, mPaddingLeft + width,
                        mPaddingTop + height);
            }
        }
    }

    /**
     * Window dim belongs between the application content and the dialog/panel
     * that requested it. The shell has no separate window surfaces, so draw
     * the scrim at the same z-order boundary inside the shared decor.
     */
    @Override
    protected void dispatchDraw(Canvas canvas) {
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
