package android.view.inputmethod;

import android.os.IBinder;
import android.os.ResultReceiver;
import android.view.View;

/**
 * AOSP {@code android.view.inputmethod.InputMethodManager}: the client-side
 * handle on the input method service. The desktop has no soft keyboard to
 * present - host text arrives as ordinary key events - but the served-view
 * and visibility bookkeeping is real, so WindowInsetsControllerCompat and
 * text editors can focus a field and toggle the IME state without a wall.
 *
 * <p>Host deviation: showing or hiding the soft input only records the
 * requested state; no on-screen keyboard is presented.
 */
public final class InputMethodManager {

    private View servedView;
    private boolean softInputShown;

    /** AOSP: mark the view as served and request the soft keyboard. */
    public boolean showSoftInput(View view, int flags) {
        servedView = view;
        softInputShown = true;
        return true;
    }

    /** AOSP: the ResultReceiver overload reports the same outcome. */
    public boolean showSoftInput(View view, int flags,
            ResultReceiver resultReceiver) {
        return showSoftInput(view, flags);
    }

    /** AOSP: hide the soft keyboard for the window token. */
    public boolean hideSoftInputFromWindow(IBinder windowToken, int flags) {
        softInputShown = false;
        return true;
    }

    /** AOSP: the ResultReceiver overload reports the same outcome. */
    public boolean hideSoftInputFromWindow(IBinder windowToken, int flags,
            ResultReceiver resultReceiver) {
        return hideSoftInputFromWindow(windowToken, flags);
    }

    /** AOSP: toggle the requested soft-input state. */
    public void toggleSoftInputFromWindow(IBinder windowToken, int showFlags,
            int hideFlags) {
        softInputShown = !softInputShown;
    }

    /** AOSP: toggle without a window token. */
    public void toggleSoftInput(int showFlags, int hideFlags) {
        toggleSoftInputFromWindow(null, showFlags, hideFlags);
    }

    /** AOSP: whether this view is the one being edited. */
    public boolean isActive(View view) {
        return view != null && servedView == view;
    }

    /** AOSP: whether any view is being edited. */
    public boolean isActive() {
        return servedView != null;
    }

    /** AOSP: the served view accepts text while it is attached. */
    public boolean isAcceptingText() {
        return servedView != null;
    }

    /** AOSP: restart the input connection for the served view. */
    public void restartInput(View view) {
        servedView = view;
    }

    /** AOSP: the IME picker needs an installed IME; there is none. */
    public void showInputMethodPicker() {
    }

    /** AOSP: the soft-input window occupies no height on the desktop. */
    public int getInputMethodWindowVisibleHeight() {
        return 0;
    }
}
