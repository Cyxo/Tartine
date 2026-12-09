package android.view;

import android.graphics.Rect;

/** Bounds, insets and density for one desktop window. */
public class WindowMetrics {

    private Rect mBounds;
    private WindowInsets mWindowInsets;
    private float mDensity;

    /** AOSP's deprecated two-argument constructor uses mdpi density. */
    public WindowMetrics(Rect bounds, WindowInsets windowInsets) {
        this(bounds, windowInsets, 1.0f);
    }

    public WindowMetrics(Rect bounds, WindowInsets windowInsets, float density) {
        mBounds = bounds;
        mWindowInsets = windowInsets;
        mDensity = density;
    }

    public Rect getBounds() {
        return mBounds;
    }

    public float getDensity() {
        return mDensity;
    }

    public WindowInsets getWindowInsets() {
        return mWindowInsets;
    }

    @Override
    public String toString() {
        return WindowMetrics.class.getSimpleName() + ":{"
                + "bounds=" + mBounds
                + ", windowInsets=" + mWindowInsets
                + ", density=" + mDensity + "}";
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public WindowMetrics() {
    }
}
