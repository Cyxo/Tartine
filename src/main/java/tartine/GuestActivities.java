package tartine;

import android.app.Activity;
import android.content.Intent;
import android.view.ViewRootImpl;
import java.util.ArrayDeque;
import java.util.Deque;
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
 * <p>Everything runs on the guest main-looper thread (the render loop drains
 * the queue there, and guest code calls {@code startActivity}/{@code finish}
 * from that same thread), so the stack needs no locking. Only the top activity
 * is resumed; the activities below it are stopped, and finishing the top
 * resumes the next one. An empty stack asks the host to close the window.
 */
final class GuestActivities implements ActivityTaskManager.Host {
    private static final Logger log =
            Logger.getLogger(GuestActivities.class.getName());

    private final ClassLoader loader;
    private final ViewRootImpl root;
    private final Runnable onEmpty;
    private final Deque<Activity> stack = new ArrayDeque<>();

    GuestActivities(ClassLoader loader, ViewRootImpl root, Runnable onEmpty) {
        this.loader = loader;
        this.root = root;
        this.onEmpty = onEmpty;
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
        activity.setIntent(intent);
        stack.push(activity);
        createStartResume(activity);
        attach(activity);
        log.info("activities: launched " + activity.getClass().getName());
    }

    /**
     * ActivityThread.handleLaunchActivity parity for a guest startActivity:
     * pause the current top, create/start/resume the new activity, stop the
     * predecessor, then swap the decor on the shared root.
     */
    @Override
    public void startActivity(Intent intent,
            ActivityTaskManager.ResolvedActivity resolved) {
        Activity activity = instantiate(resolved.className());
        if (activity == null) {
            return;
        }
        if (resolved.theme() != 0) {
            activity.setTheme(resolved.theme());
        }
        activity.setIntent(intent);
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
            stack.remove(activity);
            destroy(activity);
            resumeTop();
            return;
        }
        stop(previous);
        attach(activity);
        log.info("activities: started " + resolved.className()
                + " (depth " + stack.size() + ")");
    }

    /**
     * ActivityThread.handleDestroyActivity parity for finish(): tear the
     * activity down, and when it was on top resume the next one on the same
     * root. Finishing the last activity empties the task, which the desktop
     * maps to closing the window.
     */
    @Override
    public void finishActivity(Activity activity) {
        if (!stack.contains(activity)) {
            log.info("activities: finish ignored (not running): "
                    + activity.getClass().getName());
            return;
        }
        boolean top = activity.equals(stack.peek());
        if (top) {
            pause(activity);
        }
        stack.remove(activity);
        stop(activity);
        destroy(activity);
        log.info("activities: finished " + activity.getClass().getName()
                + " (depth " + stack.size() + ")");
        if (top) {
            resumeTop();
        }
    }

    /**
     * Window close: tear down every remaining activity, top first. Best
     * effort — a guest gap in one teardown must not mask the others.
     */
    void closeAll() {
        while (!stack.isEmpty()) {
            Activity activity = stack.pop();
            pause(activity);
            stop(activity);
            destroy(activity);
        }
        root.die(false);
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
            next.performResume();
        } catch (RuntimeException | Error e) {
            log.info("activities: resume of " + next.getClass().getName()
                    + " failed: " + e);
        }
        attach(next);
    }

    private static void createStartResume(Activity activity) {
        activity.performCreate(null);
        activity.performStart();
        activity.performResume();
    }

    /** handleResumeActivity's wm.addView(decor) on the shared root. */
    private void attach(Activity activity) {
        root.setView(activity.getWindow().getDecorView());
        root.windowFocusChanged(true);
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
