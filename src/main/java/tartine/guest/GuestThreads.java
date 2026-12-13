package tartine.guest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import tartine.tx.TranslatedLoader;

/**
 * {@code java.lang.Thread} context-classloader bridge and package-worker
 * lifecycle. Guest code (Kotlinx coroutines above all) saves and restores
 * context loaders on its worker threads. The raw host loader must never leak
 * into guest frames, so the getter answers the guest-safe
 * {@link GuestClassLoader} facade and the setter only accepts loaders that
 * facade already proved guest-safe.
 */
public final class GuestThreads {
    private static final Logger log = Logger.getLogger(GuestThreads.class.getName());
    private static final long SHUTDOWN_JOIN_MILLIS = 2_000;

    private GuestThreads() {
    }

    /** The thread's context loader as a guest facade, never a host loader. */
    public static ClassLoader getContextClassLoader(Thread thread) {
        ClassLoader loader = thread.getContextClassLoader();
        if (loader == null || loader instanceof GuestClassLoader) {
            return loader;
        }
        if (loader instanceof TranslatedLoader translated) {
            return new GuestClassLoader(translated);
        }
        return null; // a host application loader is not guest-reachable
    }

    /** Installs only guest-safe loaders; anything else is ignored. */
    public static void setContextClassLoader(Thread thread,
            ClassLoader loader) {
        if (loader == null || loader instanceof GuestClassLoader
                || loader instanceof TranslatedLoader) {
            thread.setContextClassLoader(loader);
        }
    }

    /**
     * Best-effort package shutdown after the last window has torn down its
     * activities. Every live worker carrying this package's context loader
     * (raw or guest facade) is interrupted, then joined under one bounded
     * budget. The calling guest main thread is left alone so it can finish
     * closing its loader and return to the CLI. Other packages and host
     * threads are never touched.
     *
     * @return the number of matching workers still alive after the join
     *         budget; the host uses this only for diagnostics before exiting
     *         the GUI process, which also contains unattributed stragglers
     */
    public static int shutdown(TranslatedLoader loader) {
        if (loader == null) {
            return 0;
        }
        return shutdown(loader, Thread.getAllStackTraces().keySet(),
                Thread.currentThread(), SHUTDOWN_JOIN_MILLIS);
    }

    /** Test seam with explicit candidates and join budget. */
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    static int shutdown(ClassLoader owner, Iterable<Thread> candidates,
            Thread current, long joinMillis) {
        List<Thread> workers = new ArrayList<>();
        for (Thread thread : candidates) {
            if (thread != current && thread.isAlive()
                    && isOwnedBy(owner, thread)) {
                workers.add(thread);
            }
        }
        for (Thread worker : workers) {
            try {
                worker.interrupt();
            } catch (RuntimeException failure) {
                log.log(Level.FINE, "guest worker interrupt failed: "
                        + worker.getName(), failure);
            }
        }
        long deadline = System.nanoTime()
                + TimeUnit.MILLISECONDS.toNanos(joinMillis);
        boolean interrupted = false;
        for (Thread worker : workers) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                break;
            }
            try {
                worker.join(Math.max(1,
                        TimeUnit.NANOSECONDS.toMillis(remaining)));
            } catch (InterruptedException interruptedJoin) {
                interrupted = true;
                break;
            }
        }
        if (interrupted) {
            current.interrupt();
        }
        int alive = 0;
        for (Thread worker : workers) {
            if (worker.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    /** Identity, not loader equality, defines package ownership. */
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private static boolean isOwnedBy(ClassLoader owner, Thread thread) {
        ClassLoader context = thread.getContextClassLoader();
        return context == owner || context instanceof GuestClassLoader guest
                && guest.tartineLoader() == owner;
    }
}
