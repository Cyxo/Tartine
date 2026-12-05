package android.util;

/**
 * AOSP {@code android.util.CloseGuard}: the resource-leak tracker OkHttp
 * instruments its response bodies with. A caller {@link #open}s the guard
 * when a closeable is handed out, {@link #close}s it on the matching close,
 * and {@link #warnIfOpen()} reports the leak with the allocation stack trace.
 *
 * <p>Ported from AOSP
 * {@code frameworks/base/core/java/android/util/CloseGuard.java}: the guard
 * is a process-wide singleton, allocation-site capture can be switched off,
 * and the report goes to the installed {@link Reporter} (the default logs a
 * warning instead of throwing).
 */
public final class CloseGuard {

    /** AOSP CloseGuard.Reporter: how a detected leak is surfaced. */
    public interface Reporter {
        void report(String message, Throwable allocationSite);
    }

    /** AOSP CloseGuard.DefaultReporter: logs the leak with its stack. */
    public static final class DefaultReporter implements Reporter {
        @Override
        public void report(String message, Throwable allocationSite) {
            Log.w("CloseGuard", message, allocationSite);
        }
    }

    private static final CloseGuard INSTANCE = new CloseGuard();
    private static volatile boolean stackTrackingEnabled = true;
    private static volatile Reporter reporter = new DefaultReporter();

    private boolean closed;
    private Throwable allocationSite;

    /**
     * AOSP CloseGuard's public constructor: callers such as OkHttp allocate
     * their own guard per closeable instead of sharing {@link #get()}.
     */
    public CloseGuard() {
    }

    /** AOSP CloseGuard.get: the process-wide guard instance. */
    public static CloseGuard get() {
        return INSTANCE;
    }

    /** AOSP CloseGuard.setEnabled: toggle allocation-site capture. */
    public static void setEnabled(boolean enabled) {
        stackTrackingEnabled = enabled;
    }

    /** AOSP CloseGuard.isEnabled. */
    public static boolean isEnabled() {
        return stackTrackingEnabled;
    }

    /** AOSP CloseGuard.setReporter: install the leak sink (null-rejecting). */
    public static void setReporter(Reporter newReporter) {
        if (newReporter == null) {
            throw new NullPointerException("reporter == null");
        }
        reporter = newReporter;
    }

    /** AOSP CloseGuard.getReporter. */
    public static Reporter getReporter() {
        return reporter;
    }

    /**
     * AOSP CloseGuard.open: marks the resource open and captures the
     * allocation site used to explain a later leak report.
     */
    public void open(String closer) {
        if (closer == null) {
            throw new NullPointerException("closer == null");
        }
        closed = false;
        allocationSite = stackTrackingEnabled
                ? new Throwable("Explicit termination method '" + closer
                        + "' not called")
                : null;
    }

    /** AOSP CloseGuard.close: the resource was released; forget the site. */
    public void close() {
        closed = true;
        allocationSite = null;
    }

    /** AOSP CloseGuard.warnIfOpen: report a resource that was never closed. */
    public void warnIfOpen() {
        if (closed || allocationSite == null) {
            return;
        }
        reporter.report("Explicit termination method not called",
                allocationSite);
        // A leak is reported once per open; the next open captures a new site.
        allocationSite = null;
    }
}
