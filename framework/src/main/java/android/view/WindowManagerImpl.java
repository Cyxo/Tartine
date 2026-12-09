package android.view;

import android.graphics.Rect;
import tartine.fw.DisplayConfig;

/**
 * Activity-window {@link WindowManager} for the single-desktop-window shell.
 * Application panels are children of their activity decor, drawn after the
 * content in z-order; their window coordinates are retained in the ordinary
 * {@link WindowManager.LayoutParams} consumed by {@link DecorView}.
 */
public final class WindowManagerImpl implements WindowManager {
    private final Window window;

    WindowManagerImpl(Window window) {
        if (window == null) {
            throw new NullPointerException("window");
        }
        this.window = window;
    }

    private ViewGroup decor() {
        return (ViewGroup) window.getDecorView();
    }

    @Override
    public void addView(View view, ViewGroup.LayoutParams params) {
        if (params instanceof WindowManager.LayoutParams) {
            decor().addView(view, params);
            return;
        }
        WindowManager.LayoutParams windowParams =
                new WindowManager.LayoutParams();
        windowParams.width = params.width;
        windowParams.height = params.height;
        decor().addView(view, windowParams);
    }

    @Override
    public void removeView(View view) {
        removeViewImmediate(view);
    }

    @Override
    public void removeViewImmediate(View view) {
        decor().removeView(view);
    }

    @Override
    public void updateViewLayout(View view, ViewGroup.LayoutParams params) {
        view.setLayoutParams(params);
        view.requestLayout();
    }

    @Override
    public Display getDefaultDisplay() {
        Display display = window.getDecorView().getDisplay();
        return display != null ? display : new Display();
    }

    @Override
    public WindowMetrics getCurrentWindowMetrics() {
        return desktopMetrics();
    }

    @Override
    public WindowMetrics getMaximumWindowMetrics() {
        return desktopMetrics();
    }

    private WindowMetrics desktopMetrics() {
        Rect bounds = new Rect();
        getDefaultDisplay().getRectSize(bounds);
        return new WindowMetrics(bounds,
                WindowInsets.desktop(bounds.width(), bounds.height()),
                DisplayConfig.density());
    }
}
