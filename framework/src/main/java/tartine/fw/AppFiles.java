package tartine.fw;

import java.nio.file.Path;
import java.util.function.Function;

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
    private static volatile Function<String, Path> sharedStorage;

    private AppFiles() {
    }

    /** Points the launched package's app-data directory at its host mount. */
    public static void configure(Path packageDataDir) {
        dataDir = packageDataDir;
    }

    /** Publishes the host mapper for shared-storage guest paths. */
    public static void configureSharedStorage(
            Function<String, Path> resolver) {
        sharedStorage = resolver;
    }

    /** Test seam: return to the unconfigured (in-memory) default. */
    public static void reset() {
        dataDir = null;
        sharedStorage = null;
    }

    /** Host directory backing {@code /data/data/<pkg>}, or null. */
    public static Path dataDir() {
        return dataDir;
    }

    /**
     * Maps a guest {@code /data/data/<pkg>/...} spelling to its host file
     * inside the configured app-data mount, or null when the run has no
     * mount (framework-only tests) or the path names somewhere else. Used by
     * the SQLite backend, whose JDBC driver needs a real host path.
     */
    public static Path resolveGuestPath(String guestPath) {
        Path dir = dataDir;
        if (guestPath == null) {
            return null;
        }
        String normalized = guestPath.replace('\\', '/');
        String prefix = "/data/data/";
        if (dir != null && normalized.startsWith(prefix)) {
            String rest = normalized.substring(prefix.length());
            int slash = rest.indexOf('/');
            return slash < 0 ? dir : dir.resolve(rest.substring(slash + 1));
        }
        Function<String, Path> resolver = sharedStorage;
        return resolver == null ? null : resolver.apply(guestPath);
    }
}
