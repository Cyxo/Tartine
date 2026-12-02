package tartine.fw;

import java.nio.file.Path;

/**
 * Per-package app-data directory seam. The host knows the guest
 * {@code /data/data/<pkg>} mount (see {@code tartine.runtime.Vfs}); the
 * framework module cannot see that class, so the host publishes the mapped
 * directory here before guest launch, the same way
 * {@link PermissionManager} receives its grant store.
 *
 * <p>{@code android.app.SharedPreferencesImpl} persists
 * {@code shared_prefs/<name>.xml} under this directory. An unconfigured
 * (framework-only or test) run answers {@code null} and preferences stay
 * in-memory, so nothing ever writes outside the sandbox by default.
 */
public final class AppFiles {

    private static volatile Path dataDir;

    private AppFiles() {
    }

    /** Points the launched package's app-data directory at its host mount. */
    public static void configure(Path packageDataDir) {
        dataDir = packageDataDir;
    }

    /** Test seam: return to the unconfigured (in-memory) default. */
    public static void reset() {
        dataDir = null;
    }

    /** Host directory backing {@code /data/data/<pkg>}, or null. */
    public static Path dataDir() {
        return dataDir;
    }
}
