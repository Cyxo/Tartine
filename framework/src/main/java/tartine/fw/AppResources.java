package tartine.fw;

/**
 * Installed-app resource seam holder. The host installs an
 * {@link AppResourceHost} before guest code launches (see {@code tartine.Main});
 * the framework's resource layer reads {@link #host()}, which is
 * {@code null} for framework-only runs and tests (behaviour then falls back
 * to the system baseline, e.g. {@link SystemColors}).
 */
public final class AppResources {

    private static volatile AppResourceHost host;
    private static volatile AppResourceHost frameworkHost;

    private AppResources() {
    }

    /** Installs the host resource table, or {@code null} to clear it. */
    public static void install(AppResourceHost newHost) {
        host = newHost;
    }

    /** The installed host table, or {@code null} when none is installed. */
    public static AppResourceHost host() {
        return host;
    }

    /**
     * Installs the AOSP framework resource host (compiled framework resources),
     * or {@code null} to clear it. Consulted for {@code android} package ids
     * after the installed app table and before the bitmap/color baselines.
     */
    public static void installFrameworkHost(AppResourceHost newHost) {
        frameworkHost = newHost;
    }

    /** The framework resource host, or {@code null} when none is installed. */
    public static AppResourceHost frameworkHost() {
        return frameworkHost;
    }
}
