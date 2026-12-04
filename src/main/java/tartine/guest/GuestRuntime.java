package tartine.guest;

/**
 * Read-only {@code java.lang.Runtime} facade for guest code.
 *
 * <p>{@code Runtime.getRuntime()} is rewritten by the translator to this
 * class, and every instance call on {@code java.lang.Runtime} becomes a
 * static call here. The facade exposes the harmless memory/CPU queries and a
 * no-op {@code gc}; process control ({@code exec}, {@code exit},
 * {@code halt}) and native loading stay denied at the translation pass.
 * Shutdown hooks are forwarded: they only run guest code the process already
 * runs (Sentry flushes its event queue from one).
 */
public final class GuestRuntime {
    private static final GuestRuntime INSTANCE = new GuestRuntime();

    private GuestRuntime() {
    }

    /** The singleton the translated {@code Runtime.getRuntime()} returns. */
    public static GuestRuntime getRuntime() {
        return INSTANCE;
    }

    public int availableProcessors() {
        return Runtime.getRuntime().availableProcessors();
    }

    public long totalMemory() {
        return Runtime.getRuntime().totalMemory();
    }

    public long freeMemory() {
        return Runtime.getRuntime().freeMemory();
    }

    public long maxMemory() {
        return Runtime.getRuntime().maxMemory();
    }

    /** Guest-visible GC is advisory only; the host JVM owns collection. */
    public void gc() {
        // no-op
    }

    /** AOSP Runtime.addShutdownHook: the guest thread runs at JVM exit. */
    public void addShutdownHook(Thread hook) {
        Runtime.getRuntime().addShutdownHook(hook);
    }

    /** AOSP Runtime.removeShutdownHook: unregister a previously added hook. */
    public boolean removeShutdownHook(Thread hook) {
        return Runtime.getRuntime().removeShutdownHook(hook);
    }
}
