package android.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

/**
 * AOSP {@code PopupWindow} (android-14.0.0_r1
 * core/java/android/widget/PopupWindow.java): a positioned overlay owned by
 * the activity window. The desktop shell presents it as an application panel
 * child of the owner decor, so the popup shares the window surface, input
 * routing and z-order while keeping its own width/height and x/y gravity.
 */
public class PopupWindow {

    public interface OnDismissListener {
        void onDismiss();
    }

    private final Context mContext;
    private View mContentView;
    private WindowManager mWindowManager;
    private boolean mShowing;
    private boolean mFocusable;
    private boolean mOutsideTouchable;
    private int mWidth;
    private int mHeight;
    private int mAnimationStyle;
    private Drawable mBackground;
    private OnDismissListener mOnDismissListener;

    public PopupWindow(Context context) {
        mContext = context;
    }

    public PopupWindow(View contentView) {
        this(contentView == null ? null : contentView.getContext());
        setContentView(contentView);
    }

    public PopupWindow(View contentView, int width, int height) {
        this(contentView);
        setWidth(width);
        setHeight(height);
    }

    public PopupWindow(View contentView, int width, int height,
            boolean focusable) {
        this(contentView, width, height);
        setFocusable(focusable);
    }

    public PopupWindow(int width, int height) {
        this((Context) null);
        setWidth(width);
        setHeight(height);
    }

    public PopupWindow(Context context, android.util.AttributeSet attrs) {
        this(context);
    }

    public PopupWindow(Context context, android.util.AttributeSet attrs,
            int defStyleAttr) {
        this(context);
    }

    public PopupWindow(Context context, android.util.AttributeSet attrs,
            int defStyleAttr, int defStyleRes) {
        this(context);
    }

    public void setContentView(View contentView) {
        mContentView = contentView;
    }

    public View getContentView() {
        return mContentView;
    }

    public void setWidth(int width) {
        mWidth = width;
    }

    public int getWidth() {
        return mWidth;
    }

    public void setHeight(int height) {
        mHeight = height;
    }

    public int getHeight() {
        return mHeight;
    }

    public void setFocusable(boolean focusable) {
        mFocusable = focusable;
    }

    public boolean isFocusable() {
        return mFocusable;
    }

    public void setTouchable(boolean touchable) {
    }

    public void setOutsideTouchable(boolean touchable) {
        mOutsideTouchable = touchable;
    }

    public boolean isOutsideTouchable() {
        return mOutsideTouchable;
    }

    public void setAnimationStyle(int animationStyle) {
        mAnimationStyle = animationStyle;
    }

    public int getAnimationStyle() {
        return mAnimationStyle;
    }

    public void setBackgroundDrawable(Drawable background) {
        mBackground = background;
    }

    public Drawable getBackground() {
        return mBackground;
    }

    public void setOnDismissListener(OnDismissListener listener) {
        mOnDismissListener = listener;
    }

    public void setTouchInterceptor(View.OnTouchListener listener) {
    }

    public void setClippingEnabled(boolean enabled) {
    }

    public void setOverlapAnchor(boolean overlapAnchor) {
    }

    public void setElevation(float elevation) {
    }

    public float getElevation() {
        return 0.0f;
    }

    public void setInputMethodMode(int mode) {
    }

    public void setSoftInputMode(int mode) {
    }

    public void showAsDropDown(View anchor) {
        showAsDropDown(anchor, 0, 0);
    }

    public void showAsDropDown(View anchor, int xoff, int yoff) {
        showAsDropDown(anchor, xoff, yoff, Gravity.NO_GRAVITY);
    }

    public void showAsDropDown(View anchor, int xoff, int yoff, int gravity) {
        if (anchor == null) {
            return;
        }
        int[] location = new int[2];
        anchor.getLocationOnScreen(location);
        showAtLocation(anchor, gravity, location[0] + xoff,
                location[1] + anchor.getHeight() + yoff);
    }

    public void showAtLocation(View parent, int gravity, int x, int y) {
        if (mShowing || mContentView == null) {
            return;
        }
        Context context = mContext != null ? mContext
                : parent == null ? null : parent.getContext();
        if (context == null) {
            return;
        }
        Object service = context.getSystemService(Context.WINDOW_SERVICE);
        if (!(service instanceof WindowManager windowManager)) {
            return;
        }
        WindowManager.LayoutParams params = new WindowManager.LayoutParams();
        params.width = mWidth;
        params.height = mHeight;
        params.gravity = gravity;
        params.x = x;
        params.y = y;
        params.type = WindowManager.LayoutParams.TYPE_APPLICATION_PANEL;
        if (!mFocusable) {
            params.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        }
        mWindowManager = windowManager;
        try {
            windowManager.addView(mContentView, params);
        } catch (RuntimeException unavailable) {
            mWindowManager = null;
            return;
        }
        mShowing = true;
    }

    public boolean isShowing() {
        return mShowing;
    }

    public void dismiss() {
        if (!mShowing) {
            return;
        }
        mShowing = false;
        if (mContentView != null && mContentView.getParent() != null
                && mWindowManager != null) {
            mWindowManager.removeViewImmediate(mContentView);
        }
        mWindowManager = null;
        if (mOnDismissListener != null) {
            mOnDismissListener.onDismiss();
        }
    }

    public void update() {
    }

    public void update(int width, int height) {
        setWidth(width);
        setHeight(height);
        update(mContentView == null ? 0 : mContentView.getLeft(),
                mContentView == null ? 0 : mContentView.getTop(),
                width, height);
    }

    public void update(int x, int y, int width, int height) {
        setWidth(width);
        setHeight(height);
        if (!mShowing || mContentView == null || mWindowManager == null) {
            return;
        }
        ViewGroup.LayoutParams layout = mContentView.getLayoutParams();
        if (layout instanceof WindowManager.LayoutParams params) {
            params.x = x;
            params.y = y;
            params.width = width;
            params.height = height;
            mWindowManager.updateViewLayout(mContentView, params);
        }
    }
}
