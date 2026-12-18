package tartine;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.os.Bundle;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewRootImpl;
import android.view.Window;
import android.view.WindowManager;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.logging.Logger;
import tartine.fw.ActivityTaskManager;

/**
 * Host half of the activity/navigation layer: the guest process's activity
 * stack, its lifecycle transitions, and the one {@link ViewRootImpl} every
 * activity shares. {@link ActivityTaskManager} resolves intents against the
 * manifest table and hands the launches here; this class owns the objects the
 * framework cannot (class loading, the window's decor attachment).
 *
 * <p>Same-app launches reuse the existing window: the new activity gets its
 * own {@code Window}/decor, and {@code ViewRootImpl.setView} detaches the
 * previous decor and attaches the new one on the same root, so the GL surface,
 * the input routing and the render loop are untouched.
 *
 * <p>Lifecycle work runs on the guest main-looper thread, as in
 * ActivityThread. Guest code may call {@code startActivity}/{@code finish}
 * from any thread (the API layer finishes activities from its worker pool),
 * so those entry points marshal onto the main looper before touching the
 * stack. Only the top activity is resumed; the activities below it are
 * stopped, and finishing the top resumes the next one. An empty stack asks
 * the host to close the window.
 */
final class GuestActivities implements ActivityTaskManager.Host {
    private static final Logger log =
            Logger.getLogger(GuestActivities.class.getName());

    private final ClassLoader loader;
    private final ViewRootImpl root;
    private final Runnable onEmpty;
    /** Host window orientation request ({@code ActivityInfo} constants). */
    private final IntConsumer orientationRequests;
    private final Deque<Activity> stack = new ArrayDeque<>();
    private final Deque<Runnable> pendingLifecycle = new ArrayDeque<>();
    private boolean lifecycleBusy;
    /** Pending result requests, keyed by the launched activity. */
    private final Map<Activity, ResultRequest> results =
            new IdentityHashMap<>();
    /**
     * Floating-window activities (Theme.Dialog) presented as centered
     * application panels over the underlying activity's decor instead of
     * replacing it on the shared root.
     */
    private final Map<Activity, View> panels = new IdentityHashMap<>();

    /** Who to notify, and with what request code, when a child finishes. */
    private record ResultRequest(Activity caller, int requestCode) {
    }

    GuestActivities(ClassLoader loader, ViewRootImpl root, Runnable onEmpty) {
        this(loader, root, onEmpty, orientation -> { });
    }

    GuestActivities(ClassLoader loader, ViewRootImpl root, Runnable onEmpty,
            IntConsumer orientationRequests) {
        this.loader = loader;
        this.root = root;
        this.onEmpty = onEmpty;
        this.orientationRequests = orientationRequests;
    }

    /** The resumed activity, or null once the stack is empty. */
    Activity current() {
        return stack.peek();
    }

    /** Stack depth, bottom-first launch order (test/debug seam). */
    int depth() {
        return stack.size();
    }

    /**
     * Brings up the launcher activity. Unlike a guest-initiated launch there
     * is no predecessor to pause, and a lifecycle failure propagates so the
     * caller can abort the window bring-up.
     */
    void launchInitial(Activity activity, Intent intent) {
        runLifecycle(() -> launchInitialOnMain(activity, intent));
    }

    private void launchInitialOnMain(Activity activity, Intent intent) {
        activity.setIntent(intent);
        stack.push(activity);
        createStartResume(activity);
        if (isCurrent(activity)) {
            attach(activity);
            log.info("activities: launched " + activity.getClass().getName());
        }
    }

    /**
     * ActivityThread.handleLaunchActivity parity for a guest startActivity:
     * pause the current top, create/start/resume the new activity, stop the
     * predecessor, then swap the decor on the shared root.
     */
    @Override
    public void startActivity(Intent intent,
            ActivityTaskManager.ResolvedActivity resolved) {
        onMain(() -> startActivityOnMain(intent, resolved, null, 0));
    }

    @Override
    public void startActivityForResult(Intent intent,
            ActivityTaskManager.ResolvedActivity resolved, Activity caller,
            int requestCode) {
        onMain(() -> startActivityOnMain(intent, resolved, caller,
                requestCode));
    }

    private void startActivityOnMain(Intent intent,
            ActivityTaskManager.ResolvedActivity resolved, Activity caller,
            int requestCode) {
        Activity activity = instantiate(resolved.className());
        if (activity == null) {
            return;
        }
        if (resolved.theme() != 0) {
            activity.setTheme(resolved.theme());
        }
        activity.setIntent(intent);
        if (caller != null) {
            results.put(activity, new ResultRequest(caller, requestCode));
        }
        Activity previous = stack.peek();
        pause(previous);
        stack.push(activity);
        try {
            createStartResume(activity);
        } catch (RuntimeException | Error e) {
            // A failed launch must not strand the window on a half-created
            // activity: drop it and put the predecessor back on screen.
            log.info("activities: launch of " + resolved.className()
                    + " failed: " + e);
            results.remove(activity);
            stack.remove(activity);
            destroy(activity);
            resumeTop();
            return;
        }
        if (!activity.getWindow().isFloating()) {
            // A dialog-themed activity keeps the activity below visible and
            // started; it only loses focus until the dialog finishes.
            stop(previous);
        }
        if (isCurrent(activity)) {
            attach(activity);
            log.info("activities: started " + resolved.className()
                    + " (depth " + stack.size() + ")");
        }
    }

    /**
     * ActivityThread.handleDestroyActivity parity for finish(): tear the
     * activity down, and when it was on top resume the next one on the same
     * root. Finishing the last activity empties the task, which the desktop
     * maps to closing the window.
     */
    @Override
    public void finishActivity(Activity activity) {
        onMain(() -> finishActivityOnMain(activity));
    }

    private void finishActivityOnMain(Activity activity) {
        if (!stack.contains(activity)) {
            log.info("activities: finish ignored (not running): "
                    + activity.getClass().getName());
            return;
        }
        boolean top = activity.equals(stack.peek());
        final boolean floating = activity.getWindow().isFloating();
        if (top) {
            pause(activity);
        }
        stack.remove(activity);
        detach(activity);
        stop(activity);
        destroy(activity);
        log.info("activities: finished " + activity.getClass().getName()
                + " (depth " + stack.size() + ")");
        if (top) {
            deliverResult(activity);
            if (floating) {
                // The underlying activity was never stopped, so only
                // resume it; its decor stayed attached the whole time.
                resumeWithoutStart();
            } else {
                resumeTop();
            }
        }
    }

    /** Resume the next activity without a fresh start (floating dismissal). */
    private void resumeWithoutStart() {
        Activity next = stack.peek();
        if (next == null) {
            log.info("activities: task empty");
            onEmpty.run();
            return;
        }
        try {
            next.performResume();
        } catch (RuntimeException | Error e) {
            log.info("activities: resume of " + next.getClass().getName()
                    + " failed: " + e);
        }
        if (isCurrent(next)) {
            root.windowFocusChanged(true);
        }
    }

    /**
     * ActivityThread.handleSendResult parity: a child launched through
     * startActivityForResult hands its result (CANCELED unless setResult ran)
     * to the caller before the caller resumes. A caller that finished while
     * the child was up has nobody to notify.
     */
    private void deliverResult(Activity child) {
        ResultRequest request = results.remove(child);
        if (request == null || request.caller().isFinishing()
                || !stack.contains(request.caller())) {
            return;
        }
        try {
            request.caller().performActivityResult(request.requestCode(),
                    child.getResultCode(), child.getResultData());
        } catch (RuntimeException | Error e) {
            log.info("activities: result delivery to "
                    + request.caller().getClass().getName() + " failed: "
                    + e);
        }
    }

    /**
     * ActivityThread relaunch parity for Activity.recreate: replace the
     * instance at the same stack position, carrying its launch identity,
     * result linkage and saved state across the configuration change.
     */
    @Override
    public void recreateActivity(Activity activity) {
        onMain(() -> recreateActivityOnMain(activity));
    }

    private void recreateActivityOnMain(Activity activity) {
        if (!stack.contains(activity)) {
            log.info("activities: recreate ignored (not running): "
                    + activity.getClass().getName());
            return;
        }
        Activity replacement = instantiate(activity.getClass().getName());
        if (replacement == null) {
            return;
        }
        replacement.setTheme(activity.getThemeResId());
        replacement.setIntent(activity.getIntent());
        boolean top = activity.equals(stack.peek());
        if (top) {
            pause(activity);
        }
        activity.markChangingConfigurations();
        Bundle state = new Bundle();
        try {
            activity.performSaveInstanceState(state);
        } catch (RuntimeException | Error e) {
            log.info("activities: state save before recreate failed: " + e);
        }
        replaceActivity(activity, replacement);
        if (top) {
            stop(activity);
        }
        detach(activity);
        destroy(activity);
        try {
            attachBaseContext(replacement);
            replacement.performCreate(state);
            if (top) {
                replacement.performStart();
                replacement.performResume();
            }
        } catch (RuntimeException | Error e) {
            log.info("activities: recreate of " + activity.getClass().getName()
                    + " failed: " + e);
            stack.remove(replacement);
            results.remove(replacement);
            if (top) {
                resumeTop();
            }
            return;
        }
        if (top && isCurrent(replacement)) {
            attach(replacement);
        }
        log.info("activities: recreated " + replacement.getClass().getName()
                + " (depth " + stack.size() + ")");
    }

    /** Replaces stack and startForResult links without changing task order. */
    private void replaceActivity(Activity activity, Activity replacement) {
        List<Activity> ordered = new ArrayList<>(stack);
        ordered.set(ordered.indexOf(activity), replacement);
        stack.clear();
        for (int index = ordered.size() - 1; index >= 0; index--) {
            stack.push(ordered.get(index));
        }
        ResultRequest request = results.remove(activity);
        if (request != null) {
            results.put(replacement, request);
        }
        for (Map.Entry<Activity, ResultRequest> entry : results.entrySet()) {
            ResultRequest pending = entry.getValue();
            if (pending.caller().equals(activity)) {
                entry.setValue(new ResultRequest(replacement,
                        pending.requestCode()));
            }
        }
    }

    /**
     * Window close: tear down every remaining activity, top first. Best
     * effort — a guest gap in one teardown must not mask the others.
     */
    void closeAll() {
        results.clear();
        while (!stack.isEmpty()) {
            Activity activity = stack.pop();
            pause(activity);
            stop(activity);
            destroy(activity);
        }
        panels.clear();
        root.die(false);
    }

    /**
     * Schedules lifecycle work on the guest main looper. Guest code calls
     * these entry points from arbitrary threads (Retrofit callbacks finish
     * the loading activity), while ActivityThread always delivers lifecycle
     * transitions on the main thread as messages.
     *
     * <p>A start/finish requested by an event callback must not tear down the
     * caller inside that callback: dialogs still running their click handler
     * expect their fragment manager to survive until they return. The pumped
     * main queue gives the same message boundary as ActivityThread; without a
     * driver (framework-only tests) the action stays inline.
     */
    // Looper identity, not value equality, decides whether posting is needed.
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private void onMain(Runnable action) {
        Looper main = Looper.getMainLooper();
        if (main == null || !main.isPumping() || lifecycleBusy) {
            // No desktop driver: inline as before. Inside a lifecycle
            // transaction, keep the established queue ordering so redirects
            // and nested finishes resolve before the outer callback resumes.
            runLifecycle(action);
            return;
        }
        main.getQueue().post(() -> runLifecycle(action));
    }

    /**
     * Serializes lifecycle transactions on the main looper. A start/finish
     * requested from inside another activity's callback is queued until the
     * current transaction completes, matching ActivityThread's message
     * boundary instead of destroying an activity inside its own onStart.
     */
    private void runLifecycle(Runnable action) {
        pendingLifecycle.addLast(action);
        if (lifecycleBusy) {
            return;
        }
        lifecycleBusy = true;
        try {
            Runnable next;
            while ((next = pendingLifecycle.pollFirst()) != null) {
                next.run();
            }
        } finally {
            lifecycleBusy = false;
        }
    }

    private void resumeTop() {
        Activity next = stack.peek();
        if (next == null) {
            log.info("activities: task empty");
            onEmpty.run();
            return;
        }
        try {
            next.performStart();
            if (!isCurrent(next)) {
                return;
            }
            next.performResume();
        } catch (RuntimeException | Error e) {
            log.info("activities: resume of " + next.getClass().getName()
                    + " failed: " + e);
        }
        if (isCurrent(next)) {
            attach(next);
        }
    }

    private void createStartResume(Activity activity) {
        attachBaseContext(activity);
        CharSequence label = ActivityTaskManager.labelFor(
                activity.getClass().getName());
        if (label != null) {
            activity.setTitle(label);
        }
        int icon = ActivityTaskManager.iconFor(activity.getClass().getName());
        if (icon != 0) {
            activity.setIcon(icon);
        }
        activity.performCreate(null);
        if (!isCurrent(activity)) {
            return;
        }
        activity.performStart();
        if (!isCurrent(activity)) {
            return;
        }
        activity.performResume();
    }

    /**
     * A lifecycle callback may synchronously launch another activity and
     * finish this one. Only the surviving top may continue being resumed or
     * have its decor attached; a queued launch attaches its own top when it
     * runs.
     */
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private boolean isCurrent(Activity activity) {
        return stack.peek() == activity && !activity.isDestroyed();
    }

    /**
     * ActivityThread.handleLaunchActivity's {@code activity.attach}: every
     * activity gets its own base context before onCreate, so the whole
     * ContextWrapper surface (receivers, broadcasts, content resolver, ...)
     * works instead of NPE-ing on a null base. The protected framework method
     * is opened the same way the application attach does it in Main.
     */
    private static void attachBaseContext(Activity activity) {
        try {
            Method attach = ContextWrapper.class.getDeclaredMethod(
                    "attachBaseContext", Context.class);
            attach.setAccessible(true);
            attach.invoke(activity, new Context());
        } catch (ReflectiveOperationException | RuntimeException e) {
            log.info("activities: attachBaseContext failed: " + e
                    + (e.getCause() == null ? "" : " <- " + e.getCause()));
        }
    }

    /** handleResumeActivity's wm.addView(decor) on the shared root. */
    private void attach(Activity activity) {
        Window window = activity.getWindow();
        View decor = window.getDecorView();
        if (window.isFloating()) {
            Activity base = baseActivity(activity);
            if (base != null) {
                Object service = base.getSystemService(Context.WINDOW_SERVICE);
                if (service instanceof WindowManager windowManager) {
                    WindowManager.LayoutParams params = window.getAttributes();
                    if (params.gravity == Gravity.NO_GRAVITY) {
                        params.gravity = Gravity.CENTER;
                    }
                    panels.put(activity, decor);
                    windowManager.addView(decor, params);
                    return;
                }
            }
        }
        // AOSP WindowManager applies the activity's requested orientation
        // when its window becomes the top one; the desktop twin asks the
        // host display to swap the window aspect instead of rotating pixels.
        orientationRequests.accept(ActivityTaskManager.orientationFor(
                activity.getClass().getName()));
        root.setView(decor);
        root.windowFocusChanged(true);
    }

    /** The nearest non-floating activity below {@code activity} in the task. */
    private Activity baseActivity(Activity activity) {
        boolean seen = false;
        for (Activity candidate : stack) {
            if (!seen) {
                if (candidate.equals(activity)) {
                    seen = true;
                }
                continue;
            }
            if (!candidate.getWindow().isFloating()) {
                return candidate;
            }
        }
        return null;
    }

    /** Drops a floating activity's panel decor (root decors swap on attach). */
    private void detach(Activity activity) {
        panels.remove(activity);
        View decor = activity.getWindow().getDecorView();
        ViewParent parent = decor.getParent();
        if (parent instanceof ViewGroup group) {
            group.removeView(decor);
        }
    }

    private Activity instantiate(String className) {
        try {
            Class<?> type = loader.loadClass(className);
            return (Activity) type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException | LinkageError
                | RuntimeException e) {
            log.info("activities: cannot instantiate " + className + ": " + e);
            return null;
        }
    }

    private static void pause(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            activity.performPause();
        } catch (RuntimeException | Error e) {
            log.info("activities: pause failed: " + e);
        }
    }

    private static void stop(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            activity.performStop();
        } catch (RuntimeException | Error e) {
            log.info("activities: stop failed: " + e);
        }
    }

    private static void destroy(Activity activity) {
        try {
            activity.performDestroy();
        } catch (RuntimeException | Error e) {
            log.info("activities: destroy failed: " + e);
        }
    }
}
