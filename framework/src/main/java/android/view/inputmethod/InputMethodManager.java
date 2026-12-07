package android.view.inputmethod;

import android.os.IBinder;
import android.os.ResultReceiver;
import android.view.View;

/**
 * AOSP {@code android.view.inputmethod.InputMethodManager}: the client-side
 * handle on the input method service. The desktop has no soft keyboard to
 * present, but the served-view, connection and visibility bookkeeping is
 * real, and host text commits to the current editor like an IME commit.
 *
 * <p>Host deviation: showing or hiding the soft input only records the
 * requested state; no on-screen keyboard is presented.
 */
public final class InputMethodManager {

    private View servedView;
    private InputConnection currentConnection;
    private boolean softInputShown;
    private int selectionStart;
    private int selectionEnd;
    private int candidatesStart;
    private int candidatesEnd;

    /**
     * AOSP: mark the view as served and request the soft keyboard. Starting
     * input also opens the view's input connection, as the real manager does
     * when it binds an editor.
     */
    public boolean showSoftInput(View view, int flags) {
        if (view == null) {
            return false;
        }
        servedView = view;
        currentConnection = view.onCreateInputConnection(new EditorInfo());
        softInputShown = true;
        return true;
    }

    /**
     * Host text input: commit typed characters to the served editor, the way
     * an IME would. Returns false when no editor is being served so the
     * caller can fall back to ordinary key events.
     */
    public boolean tartineCommitText(CharSequence text) {
        return currentConnection != null
                && currentConnection.commitText(text, 1);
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

    /**
     * AOSP: publish the served editor's selection and composing-region
     * bounds. There is no remote IME on the desktop, so the authoritative
     * client-side state is retained here for subsequent input monitoring.
     */
    public void updateSelection(View view, int selStart, int selEnd,
            int candidatesStart, int candidatesEnd) {
        if (view == null || servedView != view) {
            return;
        }
        selectionStart = selStart;
        selectionEnd = selEnd;
        this.candidatesStart = candidatesStart;
        this.candidatesEnd = candidatesEnd;
    }

    /** Host input-monitoring snapshot: selection then composing bounds. */
    int[] tartineSelection() {
        return new int[] {selectionStart, selectionEnd,
            candidatesStart, candidatesEnd};
    }

    /** AOSP: restart the input connection for the served view. */
    public void restartInput(View view) {
        servedView = view;
        if (view != null) {
            currentConnection = view.onCreateInputConnection(new EditorInfo());
        }
    }

    /** AOSP: the IME picker needs an installed IME; there is none. */
    public void showInputMethodPicker() {
    }

    /** AOSP: the soft-input window occupies no height on the desktop. */
    public int getInputMethodWindowVisibleHeight() {
        return 0;
    }
}
