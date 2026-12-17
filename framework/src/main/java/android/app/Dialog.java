package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.ActionMode;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.SearchEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.window.OnBackInvokedDispatcher;
import android.window.WindowOnBackInvokedDispatcher;

/**
 * Tartine: a dialog window shell, ported minimally from AOSP
 * {@code android.app.Dialog}. A device dialog owns a {@code PhoneWindow}; the
 * shell pairs it with the same flattened {@link Window} an activity uses, so
 * AppCompat/ComponentDialog subclasses that build their content through
 * {@code getWindow()} see a decor and a content container.
 *
 * <p>Application dialogs are decor overlays in the owner's activity window,
 * matching the single-desktop-window popup model. Their own window attributes
 * control placement and size; dismissing detaches that overlay.
 */
public class Dialog implements DialogInterface, Window.Callback {

    /** AOSP android.R.attr.dialogTheme. */
    private static final int ATTR_DIALOG_THEME = 0x01010308;

    private final Context mContext;
    private final Window mWindow;
    private final WindowManager mWindowManager;
    private final WindowOnBackInvokedDispatcher mOnBackInvokedDispatcher =
            new WindowOnBackInvokedDispatcher();
    private Activity mOwnerActivity;

    private boolean mCreated;
    private boolean mShowing;
    private boolean mCancelable = true;
    private boolean mCanceled;
    private CharSequence mTitle;

    private DialogInterface.OnCancelListener mOnCancelListener;
    private DialogInterface.OnDismissListener mOnDismissListener;
    private DialogInterface.OnShowListener mOnShowListener;

    /** AOSP Dialog(Context): a theme-less dialog. */
    public Dialog(Context context) {
        this(context, 0);
    }

    /** AOSP Dialog(Context, int): apply the theme to the dialog's own context. */
    public Dialog(Context context, int themeResId) {
        this(context, themeResId, true);
    }

    /** AOSP Dialog(Context, int, boolean), including its theme overlay. */
    Dialog(Context context, int themeResId, boolean createContextThemeWrapper) {
        if (createContextThemeWrapper) {
            int resolvedTheme = themeResId;
            if (resolvedTheme == 0) {
                TypedValue value = new TypedValue();
                context.getTheme().resolveAttribute(ATTR_DIALOG_THEME, value, true);
                resolvedTheme = value.resourceId;
            }
            mContext = new ContextThemeWrapper(context, resolvedTheme);
        } else {
            mContext = context;
        }
        mWindow = new Window(mContext);
        mWindowManager = (WindowManager) mContext.getSystemService(
                Context.WINDOW_SERVICE);
        mWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        mWindow.setDimAmount(0.5f);
        // AOSP Dialog's constructor installs itself before AppCompat wraps
        // the callback to intercept panel and action-mode traffic.
        mWindow.setCallback(this);
        // AOSP Dialog's constructor (android-14.0.0_r1 Dialog.java:218).
        mWindow.setGravity(Gravity.CENTER);
    }

    /** AOSP Dialog(Context, boolean, OnCancelListener). */
    protected Dialog(Context context, boolean cancelable,
            DialogInterface.OnCancelListener cancelListener) {
        this(context, 0, true);
        mCancelable = cancelable;
        mOnCancelListener = cancelListener;
    }

    public Context getContext() {
        return mContext;
    }

    public final void setOwnerActivity(Activity activity) {
        mOwnerActivity = activity;
    }

    public final Activity getOwnerActivity() {
        return mOwnerActivity;
    }

    public Window getWindow() {
        return mWindow;
    }

    /** AOSP Dialog.getLayoutInflater: the inflater scoped to the dialog theme. */
    public LayoutInflater getLayoutInflater() {
        return LayoutInflater.from(mContext);
    }

    /** AOSP Dialog.getOnBackInvokedDispatcher: this dialog window's queue. */
    public OnBackInvokedDispatcher getOnBackInvokedDispatcher() {
        return mOnBackInvokedDispatcher;
    }

    /**
     * AOSP Dialog.getCurrentFocus: the focused view inside this dialog's
     * window, not the decor itself ({@code mWindow != null ?
     * mWindow.getCurrentFocus() : null}).
     */
    public View getCurrentFocus() {
        return mWindow != null ? mWindow.getCurrentFocus() : null;
    }

    /** AOSP Dialog.requestWindowFeature: forwarded to this dialog's window. */
    public boolean requestWindowFeature(int featureId) {
        return mWindow != null && mWindow.requestFeature(featureId);
    }

    public Bundle onSaveInstanceState() {
        Bundle bundle = new Bundle();
        bundle.putString("android:dialog:title", mTitle == null ? null : mTitle.toString());
        return bundle;
    }

    protected void onCreate(Bundle savedInstanceState) {
        // no content of its own; subclasses inflate their layout
    }

    protected void onStart() {
    }

    protected void onStop() {
    }

    /** AOSP Dialog.show(): create, start and attach the dialog decor. */
    public void show() {
        if (mShowing) {
            mWindow.getDecorView().setVisibility(View.VISIBLE);
            return;
        }
        mCanceled = false;
        if (!mCreated) {
            onCreate(null);
            mCreated = true;
        }
        onStart();
        if (mWindowManager != null) {
            mWindowManager.addView(mWindow.getDecorView(),
                    mWindow.getAttributes());
        }
        mWindow.getDecorView().setVisibility(View.VISIBLE);
        mShowing = true;
        if (mOnShowListener != null) {
            mOnShowListener.onShow(this);
        }
    }

    /** Hide without stopping or detaching; a later show reuses the decor. */
    public void hide() {
        if (mShowing) {
            mWindow.getDecorView().setVisibility(View.GONE);
        }
    }

    /** AOSP Dialog.dismiss(): detach, stop, then notify the listener. */
    public void dismiss() {
        if (!mShowing) {
            return;
        }
        try {
            if (mWindowManager != null) {
                mWindowManager.removeViewImmediate(mWindow.getDecorView());
            }
        } finally {
            onStop();
            mShowing = false;
            mCreated = false;
            if (mOnDismissListener != null) {
                mOnDismissListener.onDismiss(this);
            }
        }
    }

    /** AOSP Dialog.dismissDialog is package-private; kept for API parity. */
    void dismissDialog() {
        dismiss();
    }

    public void setCancelable(boolean flag) {
        mCancelable = flag;
    }

    public void setCanceledOnTouchOutside(boolean cancel) {
        if (cancel && !mCancelable) {
            mCancelable = true;
        }
    }

    public boolean isShowing() {
        return mShowing && mWindow.getDecorView().getVisibility() == View.VISIBLE;
    }

    public void setOnCancelListener(DialogInterface.OnCancelListener listener) {
        mOnCancelListener = listener;
        mCanceled = false;
    }

    public void setOnDismissListener(DialogInterface.OnDismissListener listener) {
        mOnDismissListener = listener;
    }

    public void setOnShowListener(DialogInterface.OnShowListener listener) {
        mOnShowListener = listener;
    }

    /** AOSP Dialog.cancel(): notify once, then dismiss even without a listener. */
    public void cancel() {
        if (!mCanceled) {
            mCanceled = true;
            if (mOnCancelListener != null) {
                mOnCancelListener.onCancel(this);
            }
        }
        dismiss();
    }

    protected void onCancel() {
    }

    /** AOSP Dialog.onBackPressed: cancel when cancelable, else nothing. */
    public void onBackPressed() {
        if (mCancelable) {
            cancel();
        }
    }

    public boolean dispatchKeyEvent(KeyEvent event) {
        return event != null && event.getKeyCode() == KeyEvent.KEYCODE_BACK
                && event.getAction() == KeyEvent.ACTION_UP && dispatchBack();
    }

    private boolean dispatchBack() {
        if (mOnBackInvokedDispatcher.hasCallback()) {
            mOnBackInvokedDispatcher.onBackInvoked();
        } else {
            onBackPressed();
        }
        return true;
    }

    public boolean dispatchKeyShortcutEvent(KeyEvent event) {
        return false;
    }

    public boolean dispatchTouchEvent(MotionEvent event) {
        return mWindow.superDispatchTouchEvent(event);
    }

    public boolean dispatchTrackballEvent(MotionEvent event) {
        return mWindow.superDispatchTrackballEvent(event);
    }

    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return mWindow.superDispatchGenericMotionEvent(event);
    }

    public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent event) {
        return false;
    }

    public View onCreatePanelView(int featureId) {
        return null;
    }

    public boolean onCreatePanelMenu(int featureId, Menu menu) {
        return false;
    }

    public boolean onPreparePanel(int featureId, View view, Menu menu) {
        return true;
    }

    public boolean onMenuOpened(int featureId, Menu menu) {
        return true;
    }

    public boolean onMenuItemSelected(int featureId, MenuItem item) {
        return false;
    }

    public void onWindowAttributesChanged(WindowManager.LayoutParams attrs) {
        if (mShowing && mWindowManager != null) {
            mWindowManager.updateViewLayout(mWindow.getDecorView(), attrs);
        }
    }

    public void onContentChanged() {
    }

    public void onWindowFocusChanged(boolean hasFocus) {
    }

    public void onAttachedToWindow() {
    }

    public void onDetachedFromWindow() {
    }

    public void onPanelClosed(int featureId, Menu menu) {
    }

    public boolean onSearchRequested() {
        return false;
    }

    public boolean onSearchRequested(SearchEvent searchEvent) {
        return false;
    }

    public ActionMode onWindowStartingActionMode(ActionMode.Callback callback) {
        return null;
    }

    public ActionMode onWindowStartingActionMode(ActionMode.Callback callback,
            int type) {
        return null;
    }

    public void onActionModeStarted(ActionMode mode) {
    }

    public void onActionModeFinished(ActionMode mode) {
    }

    public boolean onKeyDown(int keyCode, KeyEvent event) {
        return false;
    }

    public boolean onKeyUp(int keyCode, KeyEvent event) {
        return false;
    }

    public void setTitle(CharSequence title) {
        mTitle = title;
    }

    public void setTitle(int titleId) {
        setTitle(mContext.getText(titleId));
    }

    public CharSequence getTitle() {
        return mTitle;
    }

    public void setContentView(int layoutResID) {
        setContentView(LayoutInflater.from(mContext).inflate(layoutResID, null));
    }

    public void setContentView(View view) {
        mWindow.setContentView(view);
    }

    public void setContentView(View view, ViewGroup.LayoutParams params) {
        mWindow.setContentView(view, params);
    }

    public void addContentView(View view, ViewGroup.LayoutParams params) {
        View decor = mWindow.getDecorView();
        if (decor instanceof ViewGroup) {
            ((ViewGroup) decor).addView(view, params);
        }
    }

    public View findViewById(int id) {
        return mWindow.getDecorView().findViewById(id);
    }

    /** AOSP Dialog.closeOptionsMenu / openOptionsMenu: no menu layer yet. */
    public void closeOptionsMenu() {
    }

    public void openOptionsMenu() {
    }

    public void setVolumeControlStream(int streamType) {
    }

    public int getVolumeControlStream() {
        return 0;
    }

    /** AOSP Dialog.setCancelMessage/setDismissMessage: handler plumbing only. */
    public void setCancelMessage(android.os.Message msg) {
    }

    public void setDismissMessage(android.os.Message msg) {
    }

    /** AOSP Dialog.getWindow().getAttributes() convenience for subclasses. */
    public WindowManager.LayoutParams getWindowAttributes() {
        return mWindow.getAttributes();
    }

    /** AOSP Dialog.OnDismissListener (Dialog-scoped, distinct from the interface one). */
    public interface OnDismissListener {
        void onDismiss(DialogInterface dialog);
    }

    /** AOSP Dialog.OnShowListener (Dialog-scoped). */
    public interface OnShowListener {
        void onShow(DialogInterface dialog);
    }

    /** AOSP Dialog.OnCancelListener (Dialog-scoped). */
    public interface OnCancelListener {
        void onCancel(DialogInterface dialog);
    }
}
