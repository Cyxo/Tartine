package android.widget;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Tartine: application popup surface. The desktop shell presents popup content
 * as a small dialog overlay inside the owner's window; width, height and
 * drop-down anchors are recorded for layout callers that read them back.
 */
public class PopupWindow {

    public interface OnDismissListener {
        void onDismiss();
    }

    private final Context mContext;
    private View mContentView;
    private Dialog mDialog;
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
        showAtLocation(anchor, 0, 0, 0);
    }

    public void showAsDropDown(View anchor, int xoff, int yoff) {
        showAtLocation(anchor, 0, xoff, yoff);
    }

    public void showAsDropDown(View anchor, int xoff, int yoff, int gravity) {
        showAtLocation(anchor, gravity, xoff, yoff);
    }

    public void showAtLocation(View parent, int gravity, int x, int y) {
        if (mContentView == null || mContext == null) {
            return;
        }
        if (mDialog == null) {
            mDialog = new Dialog(mContext);
            mDialog.setContentView(mContentView);
        }
        mShowing = true;
        mDialog.show();
    }

    public boolean isShowing() {
        return mShowing;
    }

    public void dismiss() {
        if (!mShowing) {
            return;
        }
        mShowing = false;
        if (mDialog != null) {
            mDialog.dismiss();
        }
        if (mOnDismissListener != null) {
            mOnDismissListener.onDismiss();
        }
    }

    public void update() {
    }

    public void update(int width, int height) {
        setWidth(width);
        setHeight(height);
    }

    public void update(int x, int y, int width, int height) {
        update(width, height);
    }
}
