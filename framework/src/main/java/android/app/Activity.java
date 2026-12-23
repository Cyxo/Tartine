package android.app;

import android.content.ComponentCallbacks2;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.ActionMode;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.SearchEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ContextMenuBuilder;
import android.view.MenuBuilder;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.concurrent.Executor;
import tartine.fw.PermissionManager;

/**
 * Tartine: minimal skeleton for the translation spike. The fw-gen closure
 * for the real class drags ActionBar/Fragment (whose nested types cannot
 * merge into existing parent files yet); grows when a wall demands members.
 *
 * <p>AOSP {@code Activity} implements {@link Window.Callback} and installs
 * itself as the window's callback in {@code attach}; AppCompat's window
 * wrapper delegates every callback method back to that activity, so the
 * shell declares the same interface.
 */
public class Activity extends ContextThemeWrapper
        implements Window.Callback, KeyEvent.Callback, ComponentCallbacks2,
        LayoutInflater.Factory2, View.OnCreateContextMenuListener {

    private MenuInflater mMenuInflater;

    /**
     * AOSP Activity.mUiThread, seeded by attach() on the main thread. The
     * shell has no attach handshake, so the creating thread (the guest main
     * looper) stands in; a future off-thread caller is posted to a Handler
     * bound to that looper instead of running inline.
     */
    private final Thread mUiThread = Thread.currentThread();

    private final android.os.Looper mUiLooper = android.os.Looper.myLooper();

    private Handler mHandler;

    public Activity() {
    }

    /**
     * AOSP Activity.runOnUiThread (Activity.java): run the action on the
     * activity's UI thread. A caller already on that thread runs the action
     * inline; otherwise it is posted through a Handler bound to the UI
     * looper (the desktop Handler delivers on the next drain).
     */
    public final void runOnUiThread(Runnable action) {
        if (Thread.currentThread() != mUiThread) {
            if (mHandler == null) {
                mHandler = new Handler(mUiLooper);
            }
            mHandler.post(action);
        } else {
            action.run();
        }
    }

    /**
     * AOSP Activity.getMenuInflater (Activity.java): the activity scopes the
     * inflater to its application context, falling back to itself before the
     * application is attached.
     */
    public MenuInflater getMenuInflater() {
        if (mMenuInflater == null) {
            mMenuInflater = new MenuInflater(
                    getApplication() != null ? getApplication() : this);
        }
        return mMenuInflater;
    }

    /**
     * AOSP Activity.requestPermissions(String[], int): resolve the requests
     * through the host consent seam and deliver the result to
     * {@link #onRequestPermissionsResult}. The desktop Handler delivers
     * inline, so the callback runs before this method returns.
     */
    public final void requestPermissions(String[] arg0, int arg1) {
        PermissionManager.request(this, arg0, arg1);
    }

    /** User-scoped overload; the desktop has one user. */
    public final void requestPermissions(String[] arg0, int arg1, int arg2) {
        requestPermissions(arg0, arg1);
    }

    /** AOSP default: subclasses override to consume the result. */
    public void onRequestPermissionsResult(int arg0, String[] arg1,
            int[] arg2) {
    }

    /** User-scoped overload forwarding to the three-argument callback. */
    public void onRequestPermissionsResult(int arg0, String[] arg1,
            int[] arg2, int arg3) {
        onRequestPermissionsResult(arg0, arg1, arg2);
    }

    /**
     * AOSP asks whether a previous denial should show rationale. The
     * desktop prompts once and remembers the answer, so there is no
     * separate rationale step.
     */
    public boolean shouldShowRequestPermissionRationale(String arg0) {
        return false;
    }

    /** User-scoped overload; the desktop has one user. */
    public boolean shouldShowRequestPermissionRationale(String arg0,
            int arg1) {
        return false;
    }

    /**
     * AOSP Activity.onCreate default: subclasses perform their own setup and
     * normally call through to super. The shell keeps the body inert (the
     * lifecycle dispatch itself lives in {@link #performCreate}).
     */
    protected void onCreate(Bundle arg0) {
    }

    /** AOSP Activity.onPostCreate: runs after onCreate returns. */
    protected void onPostCreate(Bundle arg0) {
    }

    /** AOSP Activity.onStart default. */
    protected void onStart() {
    }

    /** AOSP Activity.onResume default. */
    protected void onResume() {
    }

    /** AOSP Activity.onPostResume: runs after onResume returns. */
    protected void onPostResume() {
    }

    /** AOSP Activity.onPause default. */
    protected void onPause() {
    }

    /** AOSP Activity.onStop default. */
    protected void onStop() {
    }

    /** AOSP Activity.onRestart default. */
    protected void onRestart() {
    }

    /** AOSP Activity.onDestroy default. */
    protected void onDestroy() {
    }

    /** AOSP Activity.onSaveInstanceState default. */
    protected void onSaveInstanceState(Bundle arg0) {
    }

    /** AOSP Activity.onRestoreInstanceState default. */
    protected void onRestoreInstanceState(Bundle arg0) {
    }

    /** AOSP Activity.onCreateOptionsMenu default. */
    public boolean onCreateOptionsMenu(Menu arg0) {
        return false;
    }

    /** AOSP Activity.onCreateContextMenu default. */
    public void onCreateContextMenu(android.view.ContextMenu arg0, View arg1,
            android.view.ContextMenu.ContextMenuInfo arg2) {
    }

    /** AOSP Activity.onContextItemSelected default. */
    public boolean onContextItemSelected(MenuItem arg0) {
        return false;
    }

    /** AOSP Activity.registerForContextMenu: attach this activity listener. */
    public void registerForContextMenu(View arg0) {
        if (arg0 != null) {
            arg0.setOnCreateContextMenuListener(this);
        }
    }

    /** AOSP Activity.unregisterForContextMenu. */
    public void unregisterForContextMenu(View arg0) {
        if (arg0 != null) {
            arg0.setOnCreateContextMenuListener(null);
        }
    }

    /**
     * Builds and presents the context menu for {@code view}; the view's
     * registered listener (normally this activity) fills the menu.
     */
    public boolean showContextMenuForView(View view) {
        if (view == null) {
            return false;
        }
        ContextMenuBuilder menu = new ContextMenuBuilder(this);
        menu.setMenuInfo(view.getContextMenuInfo());
        view.createContextMenu(menu);
        if (!menu.hasVisibleItems()) {
            return false;
        }
        showContextMenuPopup(menu);
        return true;
    }

    private void showContextMenuPopup(ContextMenuBuilder menu) {
        if (mContextMenuDialog != null) {
            mContextMenuDialog.dismiss();
        }
        Dialog dialog = new Dialog(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (8.0f * getResources().getDisplayMetrics()
                .density);
        content.setPadding(padding, padding, padding, padding);
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            if (item == null || !item.isVisible()) {
                continue;
            }
            Button button = new Button(this);
            button.setText(item.getTitle());
            button.setEnabled(item.isEnabled());
            final MenuItem selected = item;
            button.setOnClickListener(v -> {
                if (mContextMenuDialog == dialog) {
                    mContextMenuDialog.dismiss();
                    mContextMenuDialog = null;
                }
                onMenuItemSelected(Window.FEATURE_CONTEXT_MENU, selected);
            });
            content.addView(button, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        dialog.setContentView(content);
        dialog.setOnDismissListener(d -> {
            if (mContextMenuDialog == dialog) {
                mContextMenuDialog = null;
            }
        });
        mContextMenuDialog = dialog;
        dialog.show();
    }

    private Dialog mContextMenuDialog;

    /** AOSP Activity.setTaskDescription: retain the task metadata record. */
    public void setTaskDescription(ActivityManager.TaskDescription description) {
        mTaskDescription = description;
    }

    private ActivityManager.TaskDescription mTaskDescription;

    /** AOSP Activity.setVolumeControlStream: no host volume routing yet. */
    public void setVolumeControlStream(int arg0) {
    }

    /** AOSP Activity.requestWindowFeature: forwarded to this window. */
    public boolean requestWindowFeature(int arg0) {
        return getWindow().requestFeature(arg0);
    }

    /** AOSP Activity.setProgressBarVisibility (deprecated, API 1). */
    @Deprecated
    public final void setProgressBarVisibility(boolean visible) {
        getWindow().setFeatureInt(Window.FEATURE_PROGRESS,
                visible ? Window.PROGRESS_VISIBILITY_ON
                        : Window.PROGRESS_VISIBILITY_OFF);
    }

    /** AOSP Activity.setProgressBarIndeterminateVisibility (deprecated). */
    @Deprecated
    public final void setProgressBarIndeterminateVisibility(boolean visible) {
        getWindow().setFeatureInt(Window.FEATURE_INDETERMINATE_PROGRESS,
                visible ? Window.PROGRESS_VISIBILITY_ON
                        : Window.PROGRESS_VISIBILITY_OFF);
    }

    /** AOSP Activity.setProgressBarIndeterminate (deprecated). */
    @Deprecated
    public final void setProgressBarIndeterminate(boolean indeterminate) {
        getWindow().setFeatureInt(Window.FEATURE_PROGRESS,
                indeterminate ? Window.PROGRESS_INDETERMINATE_ON
                        : Window.PROGRESS_INDETERMINATE_OFF);
    }

    /** AOSP Activity.setProgress: title progress command (deprecated). */
    @Deprecated
    public final void setProgress(int progress) {
        getWindow().setFeatureInt(Window.FEATURE_PROGRESS,
                progress + Window.PROGRESS_START);
    }

    /** AOSP Activity.setSecondaryProgress (deprecated). */
    @Deprecated
    public final void setSecondaryProgress(int secondaryProgress) {
        getWindow().setFeatureInt(Window.FEATURE_PROGRESS,
                secondaryProgress + Window.PROGRESS_SECONDARY_START);
    }

    /** AOSP Activity.onConfigurationChanged default: subclasses opt in. */
    public void onConfigurationChanged(Configuration configuration) {
    }

    /** AOSP Activity.onLowMemory default: no-op (ComponentCallbacks). */
    public void onLowMemory() {
    }

    /** AOSP Activity.onTrimMemory default: no-op (ComponentCallbacks2). */
    public void onTrimMemory(int level) {
    }

    /** AOSP Activity.onWindowFocusChanged default. */
    public void onWindowFocusChanged(boolean arg0) {
    }

    /** AOSP Activity.onContentChanged default. */
    public void onContentChanged() {
    }

    /**
     * AOSP Activity.invalidateOptionsMenu: the activity's options menu needs
     * rebuilding on the next open.
     */
    public void invalidateOptionsMenu() {
        mOptionsMenuDirty = true;
        closeOptionsMenu();
    }

    /** AOSP Activity.openOptionsMenu: build and present the options menu. */
    public void openOptionsMenu() {
        MenuBuilder menu = ensureOptionsMenu();
        if (!onPrepareOptionsMenu(menu) || !menu.hasVisibleItems()) {
            return;
        }
        showOptionsMenu(menu);
    }

    /** AOSP Activity.closeOptionsMenu: dismiss the presented options menu. */
    public void closeOptionsMenu() {
        if (mOptionsMenuDialog != null) {
            Dialog dialog = mOptionsMenuDialog;
            mOptionsMenuDialog = null;
            dialog.dismiss();
        }
    }

    /** AOSP Activity.onPrepareOptionsMenu default. */
    public boolean onPrepareOptionsMenu(Menu arg0) {
        return true;
    }

    /** AOSP Activity.onOptionsItemSelected default. */
    public boolean onOptionsItemSelected(MenuItem arg0) {
        return false;
    }

    private MenuBuilder ensureOptionsMenu() {
        if (mOptionsMenu == null) {
            mOptionsMenu = new MenuBuilder(this);
        }
        if (mOptionsMenuDirty) {
            mOptionsMenu.clear();
            onCreateOptionsMenu(mOptionsMenu);
            mOptionsMenuDirty = false;
        }
        return mOptionsMenu;
    }

    private void showOptionsMenu(MenuBuilder menu) {
        closeOptionsMenu();
        Dialog dialog = new Dialog(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (8.0f * getResources().getDisplayMetrics()
                .density);
        content.setPadding(padding, padding, padding, padding);
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            if (item == null || !item.isVisible()) {
                continue;
            }
            Button button = new Button(this);
            button.setText(item.getTitle());
            button.setEnabled(item.isEnabled());
            final MenuItem selected = item;
            button.setOnClickListener(v -> {
                closeOptionsMenu();
                onMenuItemSelected(Window.FEATURE_OPTIONS_PANEL, selected);
            });
            content.addView(button, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        dialog.setContentView(content);
        dialog.setOnDismissListener(d -> {
            if (mOptionsMenuDialog == dialog) {
                mOptionsMenuDialog = null;
            }
        });
        mOptionsMenuDialog = dialog;
        dialog.show();
    }

    private MenuBuilder mOptionsMenu;
    private boolean mOptionsMenuDirty = true;
    private Dialog mOptionsMenuDialog;

    /** AOSP Activity.onAttachedToWindow default. */
    public void onAttachedToWindow() {
    }

    /** AOSP Activity.onDetachedFromWindow default. */
    public void onDetachedFromWindow() {
    }

    /**
     * AOSP Activity.dispatchKeyEvent: the window's decor view tree gets the
     * first chance, then the activity's {@code onKeyDown}/{@code onKeyUp}
     * callbacks run.
     */
    public boolean dispatchKeyEvent(KeyEvent event) {
        Window win = getWindow();
        if (win.superDispatchKeyEvent(event)) {
            return true;
        }
        View decor = win.getDecorView();
        return event.dispatch(this,
                decor != null ? decor.getKeyDispatcherState() : null,
                this);
    }

    /** AOSP Activity.onKeyDown: track Back until its key-up delivery. */
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (getApplicationInfo().targetSdkVersion >= 5) {
                event.startTracking();
            } else {
                onBackPressed();
            }
            return true;
        }
        return false;
    }

    /** AOSP Activity.onKeyUp: deliver a tracked, uncanceled Back. */
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK
                && event.isTracking()
                && !event.isCanceled()) {
            onBackPressed();
            return true;
        }
        return false;
    }

    /** AOSP Activity.onKeyLongPress default. */
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        return false;
    }

    /** AOSP Activity.onKeyMultiple default. */
    public boolean onKeyMultiple(int keyCode, int repeatCount, KeyEvent event) {
        return false;
    }

    /**
     * AOSP Activity.onBackPressed: predictive-back registrations win;
     * otherwise the activity finishes. Subclasses such as ComponentActivity
     * override this to run their legacy OnBackPressedDispatcher first.
     */
    @Deprecated
    public void onBackPressed() {
        android.window.WindowOnBackInvokedDispatcher dispatcher =
                mOnBackInvokedDispatcher;
        if (dispatcher != null && dispatcher.hasCallback()) {
            dispatcher.onBackInvoked();
        } else {
            // The desktop shell has no activity transition animator, so
            // finishAfterTransition's observable behavior is finish().
            finish();
        }
    }

    /** AOSP Activity.dispatchKeyShortcutEvent: no shortcut layer yet. */
    public boolean dispatchKeyShortcutEvent(KeyEvent event) {
        return false;
    }

    /**
     * AOSP Activity.dispatchTouchEvent: the window's decor view tree gets the
     * first chance; an unhandled touch is delivered to {@link #onTouchEvent}.
     */
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (getWindow().superDispatchTouchEvent(event)) {
            return true;
        }
        return onTouchEvent(event);
    }

    /**
     * AOSP Activity.onTouchEvent default: the shell has no
     * watch-outside-touch windows, so an unconsumed touch stays unhandled.
     */
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }

    /** AOSP Activity.dispatchTrackballEvent. */
    public boolean dispatchTrackballEvent(MotionEvent event) {
        return getWindow().superDispatchTrackballEvent(event);
    }

    /** AOSP Activity.dispatchGenericMotionEvent. */
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return getWindow().superDispatchGenericMotionEvent(event);
    }

    /** AOSP Activity.dispatchPopulateAccessibilityEvent. */
    public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent event) {
        return false;
    }

    /** AOSP Activity.onCreatePanelView default: no panel view. */
    public View onCreatePanelView(int featureId) {
        return null;
    }

    /** AOSP Activity.onCreatePanelMenu: the options panel creates the menu. */
    public boolean onCreatePanelMenu(int featureId, Menu menu) {
        return featureId == Window.FEATURE_OPTIONS_PANEL
                && onCreateOptionsMenu(menu);
    }

    /** AOSP Activity.onPreparePanel: the options panel prepares the menu. */
    public boolean onPreparePanel(int featureId, View view, Menu menu) {
        return featureId == Window.FEATURE_OPTIONS_PANEL
                && onPrepareOptionsMenu(menu);
    }

    /** AOSP Activity.onMenuOpened: the options panel is accepted. */
    public boolean onMenuOpened(int featureId, Menu menu) {
        return featureId == Window.FEATURE_OPTIONS_PANEL;
    }

    /** AOSP Activity.onMenuItemSelected: dispatch options/context items. */
    public boolean onMenuItemSelected(int featureId, MenuItem item) {
        if (featureId == Window.FEATURE_OPTIONS_PANEL) {
            if (onOptionsItemSelected(item)) {
                return true;
            }
            return item instanceof android.view.MenuItemImpl
                    && ((android.view.MenuItemImpl) item).invoke();
        }
        return onContextItemSelected(item);
    }

    /** AOSP Activity.onWindowAttributesChanged default. */
    public void onWindowAttributesChanged(WindowManager.LayoutParams attrs) {
    }

    /** AOSP Activity.onPanelClosed default. */
    public void onPanelClosed(int featureId, Menu menu) {
    }

    /** AOSP Activity.onSearchRequested default: not handled. */
    public boolean onSearchRequested() {
        return false;
    }

    /** AOSP Activity.onSearchRequested(SearchEvent) default: not handled. */
    public boolean onSearchRequested(SearchEvent searchEvent) {
        return false;
    }

    /** AOSP Activity.onWindowStartingActionMode default: no action mode. */
    public ActionMode onWindowStartingActionMode(ActionMode.Callback callback) {
        return null;
    }

    /** AOSP Activity.onWindowStartingActionMode(Callback, int) default. */
    public ActionMode onWindowStartingActionMode(ActionMode.Callback callback, int type) {
        return null;
    }

    /** AOSP Activity.onActionModeStarted default. */
    public void onActionModeStarted(ActionMode mode) {
    }

    /** AOSP Activity.onActionModeFinished default. */
    public void onActionModeFinished(ActionMode mode) {
    }

    /**
     * AOSP Activity.getComponentName (line 1367): the activity's own
     * component. The device seeds {@code mComponent} in attach; the shell
     * derives it from the running class, which is the same component the host
     * launched.
     */
    public android.content.ComponentName getComponentName() {
        if (mComponent == null) {
            mComponent = new android.content.ComponentName(this, getClass());
        }
        return mComponent;
    }

    private android.content.ComponentName mComponent;

    /**
     * AOSP Activity.getOnBackInvokedDispatcher (line 4052): the per-activity
     * dispatcher AOSP seeds from the window. The shell lazily owns one; it
     * carries the registrations guests make and answers a back dispatch only
     * when the host sends one.
     */
    public android.window.OnBackInvokedDispatcher getOnBackInvokedDispatcher() {
        if (mOnBackInvokedDispatcher == null) {
            mOnBackInvokedDispatcher = new android.window.WindowOnBackInvokedDispatcher();
        }
        return mOnBackInvokedDispatcher;
    }

    private android.window.WindowOnBackInvokedDispatcher mOnBackInvokedDispatcher;

    /**
     * AOSP Activity.performCreate: pre-created callbacks, onCreate, created
     * callbacks, onPostCreate, post-created callbacks. Both the application
     * list and the activity-local list are dispatched, which is what
     * androidx.lifecycle.ReportFragment relies on.
     */
    public final void performCreate(Bundle savedInstanceState) {
        dispatchActivityPreCreated(savedInstanceState);
        onCreate(savedInstanceState);
        dispatchActivityCreated(savedInstanceState);
        onPostCreate(savedInstanceState);
        dispatchActivityPostCreated(savedInstanceState);
    }

    /** AOSP Activity.performStart. */
    public final void performStart() {
        dispatchActivityPreStarted();
        onStart();
        dispatchActivityStarted();
        dispatchActivityPostStarted();
    }

    /** AOSP Activity.performResume. */
    public final void performResume() {
        dispatchActivityPreResumed();
        onResume();
        dispatchActivityResumed();
        onPostResume();
        dispatchActivityPostResumed();
    }

    /** AOSP Activity.performPause. */
    public final void performPause() {
        dispatchActivityPrePaused();
        onPause();
        dispatchActivityPaused();
        dispatchActivityPostPaused();
    }

    /** AOSP Activity.performStop. */
    public final void performStop() {
        dispatchActivityPreStopped();
        onStop();
        dispatchActivityStopped();
        dispatchActivityPostStopped();
    }

    /** AOSP Activity.performDestroy. */
    public final void performDestroy() {
        dispatchActivityPreDestroyed();
        mDestroyed = true;
        onDestroy();
        dispatchActivityDestroyed();
        dispatchActivityPostDestroyed();
    }

    /** AOSP Activity.isFinishing: true once finish() has been called. */
    public boolean isFinishing() {
        return mFinished;
    }

    /** AOSP Activity.isDestroyed: true once performDestroy has started. */
    public boolean isDestroyed() {
        return mDestroyed;
    }

    /**
     * AOSP Activity.isChangingConfigurations: true while this instance is
     * being torn down for a configuration-driven relaunch. Ordinary desktop
     * resizes keep the running instance and leave the flag false.
     */
    public boolean isChangingConfigurations() {
        return mChangingConfigurations;
    }

    /** Host relaunch seam, called before the recreated instance is destroyed. */
    public final void markChangingConfigurations() {
        mChangingConfigurations = true;
    }

    /**
     * AOSP Activity.finish: mark finishing, then ask the activity task
     * manager to pop this activity. With no host attached (headless probes)
     * the manager is a no-op and only the flag changes, as before.
     */
    public void finish() {
        mFinished = true;
        tartine.fw.ActivityTaskManager.finish(this);
    }

    /**
     * AOSP Activity.overridePendingTransition: requests the enter/exit window
     * animations for the next activity transition. The desktop shell swaps
     * the decor immediately in {@code GuestActivities} and has no activity
     * transition animator yet, so the request is accepted with no visual
     * effect: a documented host deviation, not a missing framework symbol.
     */
    public void overridePendingTransition(int enterAnim, int exitAnim) {
        overridePendingTransition(enterAnim, exitAnim, 0);
    }

    /**
     * AOSP Activity.overridePendingTransition(int, int, int): the background
     * color only tints the transition scrim, which the desktop shell does not
     * render either. See the two-argument overload.
     */
    public void overridePendingTransition(int enterAnim, int exitAnim,
            int backgroundColor) {
    }

    private boolean mFinished;
    private boolean mDestroyed;
    private boolean mChangingConfigurations;

    // AOSP Activity result fields: a launched activity defaults to CANCELED
    // until setResult overrides it, and exactly one startForResult may be
    // pending per launch.
    public static final int RESULT_CANCELED = 0;
    public static final int RESULT_OK = -1;
    public static final int RESULT_FIRST_USER = 1;

    private int mResultCode = RESULT_CANCELED;
    private Intent mResultData;

    /** AOSP Activity.setResult(int): CANCELED plus the given code. */
    public void setResult(int resultCode) {
        setResult(resultCode, null);
    }

    /** AOSP Activity.setResult: the result the caller receives on finish. */
    public void setResult(int resultCode, Intent data) {
        mResultCode = resultCode;
        mResultData = data;
    }

    /** AOSP Activity.getResultCode. */
    public int getResultCode() {
        return mResultCode;
    }

    /** AOSP Activity.getResultData. */
    public Intent getResultData() {
        return mResultData;
    }

    /**
     * AOSP Activity.startActivityForResult: launch a same-app activity and
     * ask the task manager to deliver its result to
     * {@link #onActivityResult} when it finishes. Options are accepted for
     * signature parity; the desktop shell has no activity transition animator.
     */
    public void startActivityForResult(Intent intent, int requestCode) {
        startActivityForResult(intent, requestCode, null);
    }

    /** AOSP Activity.startActivityForResult with activity options. */
    public void startActivityForResult(Intent intent, int requestCode,
            Bundle options) {
        tartine.fw.ActivityTaskManager.startForResult(this, intent,
                requestCode);
    }

    /**
     * AOSP Activity.onActivityResult: the default does nothing; subclasses
     * (and ComponentActivity's registry dispatch) override it.
     */
    protected void onActivityResult(int requestCode, int resultCode,
            Intent data) {
    }

    /** ActivityThread.handleSendResult parity: host-side result delivery. */
    public final void performActivityResult(int requestCode, int resultCode,
            Intent data) {
        onActivityResult(requestCode, resultCode, data);
    }

    /** AOSP Activity.performSaveInstanceState. */
    public final void performSaveInstanceState(Bundle outState) {
        dispatchActivityPreSaveInstanceState(outState);
        onSaveInstanceState(outState);
        dispatchActivitySaveInstanceState(outState);
        dispatchActivityPostSaveInstanceState(outState);
    }

    private Object[] collectActivityLifecycleCallbacks() {
        synchronized (mActivityLifecycleCallbacks) {
            return mActivityLifecycleCallbacks.toArray();
        }
    }

    private void dispatchActivityPreCreated(Bundle savedInstanceState) {
        getApplication().dispatchActivityPreCreated(this, savedInstanceState);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPreCreated(this, savedInstanceState);
        }
    }

    private void dispatchActivityCreated(Bundle savedInstanceState) {
        getApplication().dispatchActivityCreated(this, savedInstanceState);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityCreated(this, savedInstanceState);
        }
    }

    private void dispatchActivityPostCreated(Bundle savedInstanceState) {
        getApplication().dispatchActivityPostCreated(this, savedInstanceState);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPostCreated(this, savedInstanceState);
        }
    }

    private void dispatchActivityPreStarted() {
        getApplication().dispatchActivityPreStarted(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPreStarted(this);
        }
    }

    private void dispatchActivityStarted() {
        getApplication().dispatchActivityStarted(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityStarted(this);
        }
    }

    private void dispatchActivityPostStarted() {
        getApplication().dispatchActivityPostStarted(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPostStarted(this);
        }
    }

    private void dispatchActivityPreResumed() {
        getApplication().dispatchActivityPreResumed(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPreResumed(this);
        }
    }

    private void dispatchActivityResumed() {
        getApplication().dispatchActivityResumed(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityResumed(this);
        }
    }

    private void dispatchActivityPostResumed() {
        getApplication().dispatchActivityPostResumed(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPostResumed(this);
        }
    }

    private void dispatchActivityPrePaused() {
        getApplication().dispatchActivityPrePaused(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPrePaused(this);
        }
    }

    private void dispatchActivityPaused() {
        getApplication().dispatchActivityPaused(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPaused(this);
        }
    }

    private void dispatchActivityPostPaused() {
        getApplication().dispatchActivityPostPaused(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPostPaused(this);
        }
    }

    private void dispatchActivityPreStopped() {
        getApplication().dispatchActivityPreStopped(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPreStopped(this);
        }
    }

    private void dispatchActivityStopped() {
        getApplication().dispatchActivityStopped(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityStopped(this);
        }
    }

    private void dispatchActivityPostStopped() {
        getApplication().dispatchActivityPostStopped(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPostStopped(this);
        }
    }

    private void dispatchActivityPreSaveInstanceState(Bundle outState) {
        getApplication().dispatchActivityPreSaveInstanceState(this, outState);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPreSaveInstanceState(this, outState);
        }
    }

    private void dispatchActivitySaveInstanceState(Bundle outState) {
        getApplication().dispatchActivitySaveInstanceState(this, outState);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivitySaveInstanceState(this, outState);
        }
    }

    private void dispatchActivityPostSaveInstanceState(Bundle outState) {
        getApplication().dispatchActivityPostSaveInstanceState(this, outState);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPostSaveInstanceState(this, outState);
        }
    }

    private void dispatchActivityPreDestroyed() {
        getApplication().dispatchActivityPreDestroyed(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPreDestroyed(this);
        }
    }

    private void dispatchActivityDestroyed() {
        getApplication().dispatchActivityDestroyed(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityDestroyed(this);
        }
    }

    private void dispatchActivityPostDestroyed() {
        getApplication().dispatchActivityPostDestroyed(this);
        Object[] callbacks = collectActivityLifecycleCallbacks();
        for (Object callback : callbacks) {
            ((Application.ActivityLifecycleCallbacks) callback)
                    .onActivityPostDestroyed(this);
        }
    }

    /**
     * AOSP Activity lines 927-928: per-Activity callback list; register and
     * unregister under the list monitor (AOSP lines 1530-1550). Dispatch is
     * inert until the shell-side lifecycle steps land.
     */
    private final ArrayList<Application.ActivityLifecycleCallbacks>
            mActivityLifecycleCallbacks =
            new ArrayList<Application.ActivityLifecycleCallbacks>();

    /** AOSP Activity lines 1530-1535. */
    public void registerActivityLifecycleCallbacks(
            Application.ActivityLifecycleCallbacks callback) {
        synchronized (mActivityLifecycleCallbacks) {
            mActivityLifecycleCallbacks.add(callback);
        }
    }

    /** AOSP Activity lines 1545-1550. */
    public void unregisterActivityLifecycleCallbacks(
            Application.ActivityLifecycleCallbacks callback) {
        synchronized (mActivityLifecycleCallbacks) {
            mActivityLifecycleCallbacks.remove(callback);
        }
    }

    /**
     * AOSP Activity.setContentView(View) (Activity.java lines 3906-3911)
     * delegates to the window; the shell pairs it with the flattened
     * window content flow.
     */
    public void setContentView(int arg0) {
        getWindow().setContentView(arg0);
    }

    public void setContentView(View arg0) {
        getWindow().setContentView(arg0);
    }

    /** AOSP Activity.findViewById: the attached window's decor tree. */
    public <T extends View> T findViewById(int arg0) {
        return getWindow().findViewById(arg0);
    }

    /** AOSP Activity.getPreferences: preferences under this activity's name. */
    public SharedPreferences getPreferences(int arg0) {
        return getSharedPreferences(getLocalClassName(), arg0);
    }

    /** AOSP Activity.getLocalClassName: class name without the package. */
    public String getLocalClassName() {
        String pkg = getPackageName();
        ComponentName component = getComponentName();
        String cls = component == null ? "" : component.getClassName();
        int packageLen = pkg.length();
        if (!cls.startsWith(pkg) || cls.length() <= packageLen
                || cls.charAt(packageLen) != '.') {
            return cls;
        }
        return cls.substring(packageLen + 1);
    }

    /**
     * AOSP Activity.setContentView(View, LayoutParams) (Activity.java lines
     * 3922+) delegates to the window with the caller's params.
     */
    public void setContentView(View arg0,
            ViewGroup.LayoutParams arg1) {
        getWindow().setContentView(arg0, arg1);
    }

    /** AOSP Activity's Factory2 hook; AppCompat overrides it for its widgets. */
    @Override
    public View onCreateView(View parent, String name, Context context,
            AttributeSet attrs) {
        return null;
    }

    /** AOSP Activity's Factory hook; delegates cannot add platform widgets. */
    @Override
    public View onCreateView(String name, Context context, AttributeSet attrs) {
        return null;
    }

    /**
     * AOSP Activity.getWindow() (Activity.java line 1350 — the device
     * answers the mWindow field created in attach at line 8969 via
     * PhoneWindow); the shell lazily owns one concrete Window per
     * activity standing in for PhoneWindow.
     */
    public Window getWindow() {
        if (mWindow == null) {
            mWindow = new Window(this);
            // AOSP Activity.attach installs the activity as the window's
            // callback (mWindow.setCallback(this)); AppCompat wraps it.
            mWindow.setCallback(this);
            // Fragment may replace the public Factory2. The private activity
            // fallback preserves AppCompatActivity.onCreateView for widgets.
            mWindow.getLayoutInflater().setPrivateFactory(this);
        }
        return mWindow;
    }

    private Window mWindow;

    /**
     * AOSP hidden {@code Activity.isChild()}: true for an activity embedded
     * in another (ActivityGroup). The shell never hosts embedded activities,
     * so AppCompat's theme/action-bar probe always answers false.
     */
    public final boolean isChild() {
        return false;
    }

    /**
     * AOSP Activity.recreate: ask the host to relaunch this activity with its
     * current intent, theme and saved instance state. AppCompat uses the same
     * path when its explicit or follow-system day/night mode changes.
     */
    public void recreate() {
        tartine.fw.ActivityTaskManager.recreate(this);
    }

    /**
     * AOSP Activity.getCurrentFocus(): the view holding input focus in this
     * activity's window, or null when no window is attached yet or nothing
     * is focused (Activity.java {@code return mWindow != null ?
     * mWindow.getCurrentFocus() : null;}).
     */
    public View getCurrentFocus() {
        return mWindow != null ? mWindow.getCurrentFocus() : null;
    }

    /** AOSP Activity.getWindowManager: the manager scoped to this window. */
    public WindowManager getWindowManager() {
        return getWindow().getWindowManager();
    }

    /** AOSP Activity.getSystemService special case for the window manager. */
    @Override
    public Object getSystemService(String name) {
        if (Context.WINDOW_SERVICE.equals(name)) {
            return getWindowManager();
        }
        return super.getSystemService(name);
    }

    /** AOSP Activity.getSystemServiceName(WindowManager.class). */
    @Override
    public String getSystemServiceName(Class<?> serviceClass) {
        if (serviceClass != null
                && serviceClass.getName().equals("android.view.WindowManager")) {
            return Context.WINDOW_SERVICE;
        }
        return super.getSystemServiceName(serviceClass);
    }

    /**
     * AOSP Activity.setTitle(CharSequence): records the title and notifies
     * the window title hooks. AppCompat reads it while building the
     * sub-decor and the action bar.
     */
    public void setTitle(CharSequence arg0) {
        mTitle = arg0;
        onTitleChanged(arg0, mTitleColor);
    }

    /** AOSP Activity.setTitle(int): resolves the resource and forwards. */
    public void setTitle(int arg0) {
        setTitle(getText(arg0));
    }

    /**
     * AOSP Activity.setTitleColor(int), deprecated but still called by old
     * themes: records the color and republishes the title.
     */
    public void setTitleColor(int arg0) {
        mTitleColor = arg0;
        onTitleChanged(mTitle, arg0);
    }

    /** AOSP Activity.getTitle(): the recorded title, null until set. */
    public final CharSequence getTitle() {
        return mTitle;
    }

    /** AOSP Activity.getTitleColor(): 0 until a theme publishes one. */
    public final int getTitleColor() {
        return mTitleColor;
    }

    /** AOSP Activity.setIcon(int): resolve the drawable and forward. */
    public void setIcon(int arg0) {
        setIcon(arg0 == 0 ? null : getResources().getDrawable(arg0));
    }

    /** AOSP Activity.setIcon(Drawable): update the window title icon. */
    public void setIcon(Drawable arg0) {
        mIcon = arg0;
        getWindow().setIcon(arg0);
    }

    /** AOSP Activity.getIcon. */
    public Drawable getIcon() {
        return mIcon;
    }

    /** AOSP Activity.onTitleChanged default: forward the new title. */
    protected void onTitleChanged(CharSequence arg0, int arg1) {
        getWindow().setTitle(arg0);
    }

    /** AOSP Activity.onChildTitleChanged default. */
    protected void onChildTitleChanged(Activity arg0, CharSequence arg1) {
    }

    private CharSequence mTitle;
    private int mTitleColor;
    private Drawable mIcon;

    /**
     * AOSP Activity.getFragmentManager() (line 3582 — the device delegates
     * to the FragmentController's HostCallbacks); the shell owns one lazy
     * manager per activity and no attached fragment history.
     */
    public FragmentManager getFragmentManager() {
        if (mFragmentManager == null) {
            mFragmentManager = new FragmentManager();
        }
        return mFragmentManager;
    }

    private FragmentManager mFragmentManager;

    /**
     * AOSP frameworks-base core/java/android/app/Activity.java:1312-1314
     * getApplication: return mApplication (set by device attach()). The
     * shell lazily owns one Application per activity standing in for the
     * process singleton (matches the interpreter's per-activity cached
     * placeholder).
     */
    public final Application getApplication() {
        if (mApplication == null) {
            mApplication = new Application();
        }
        return mApplication;
    }

    private Application mApplication;

    /**
     * AOSP frameworks-base core/java/android/app/Activity.java:1167-1169
     * getIntent: return mIntent (set by launched-intent bookkeeping in
     * device attach()/setIntent). Handless launches carry no action, data,
     * or extras: the shell lazily owns one stable empty Intent per
     * activity (matches the interpreter's cached-placeholder builtin).
     */
    public Intent getIntent() {
        if (mIntent == null) {
            mIntent = new Intent();
        }
        return mIntent;
    }

    private Intent mIntent;

    /** AOSP Activity.setIntent: replace the intent the activity was launched with. */
    public void setIntent(Intent newIntent) {
        mIntent = newIntent;
    }

    /**
     * AOSP frameworks-base core/java/android/app/Activity.java:3431-3434
     * getLastNonConfigurationInstance: mLastNonConfigurationInstances !=
     * null ? mLastNonConfigurationInstances.activity : null — the field is
     * only populated when a config change retained state (attach(), device
     * ActivityThread). A fresh activity answers null ("no config change
     * registered"); the shell retains none, same result.
     */
    public Object getLastNonConfigurationInstance() {
        return null;
    }

    /**
     * AOSP frameworks-base core/java/android/app/Activity.java:3488-3489
     * onRetainNonConfigurationInstance: the default activity retains
     * nothing (return null); subclasses override.
     */
    public Object onRetainNonConfigurationInstance() {
        return null;
    }

    /**
     * AOSP Activity.registerScreenCaptureCallback: the device registers a
     * per-activity observer that fires after a screenshot. Tartine does not
     * capture the desktop window, so the callback is accepted and never
     * invoked; unregistering is equally inert.
     */
    public void registerScreenCaptureCallback(Executor executor,
            ScreenCaptureCallback callback) {
    }

    /** AOSP Activity.unregisterScreenCaptureCallback: no capture, no callback. */
    public void unregisterScreenCaptureCallback(ScreenCaptureCallback callback) {
    }

    /** AOSP Activity.ScreenCaptureCallback: notified after a screen capture. */
    public interface ScreenCaptureCallback {
        /** Called when the user captures the activity's screen. */
        void onScreenCaptured();
    }
}
