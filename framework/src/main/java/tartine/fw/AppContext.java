package tartine.fw;

import android.app.Application;

/**
 * Process-wide application seam. The host creates the manifest
 * {@code <application>} before any activity or provider exists
 * (ActivityThread.handleBindApplication) and installs it here so every
 * context answers {@code getApplicationContext()} with the Application
 * itself, as AOSP's ContextImpl does. Framework-only runs and tests see the
 * unattached default (no application; a context is its own root).
 */
public final class AppContext {

    private static volatile Application application;

    private AppContext() {
    }

    /** Publishes the launched app's Application instance. */
    public static void install(Application app) {
        application = app;
    }

    /** Test seam: forget the installed application. */
    public static void reset() {
        application = null;
    }

    /** The installed Application, or null before launch / after reset. */
    public static Application application() {
        return application;
    }
}
