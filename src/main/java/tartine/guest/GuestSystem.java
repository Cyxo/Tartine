package tartine.guest;

import java.util.Set;

/**
 * Guest-facing {@code System.getProperty} facade.
 *
 * <p>The translator routes {@code System.getProperty(String)} and
 * {@code System.getProperty(String, String)} here. Only host-neutral,
 * read-only keys are answered; everything else returns the caller's default
 * (or {@code null}). This is deliberately a value allowlist, not a denial
 * list: host paths ({@code user.home}, {@code java.class.path}), identity,
 * and arbitrary configuration keys never leak into the guest. The standard
 * {@code java.io.tmpdir} property instead answers the guest VFS mount
 * {@code /data/local/tmp}, which is where Okio and Java libraries expect a
 * writable device temp directory.
 *
 * <p>{@code System.getSecurityManager()} also routes here and answers
 * {@code null}: Android applications run without a security manager, and
 * callers such as thread factories use the result only to choose the current
 * thread group. No host {@code SecurityManager} object is exposed.
 *
 * <p>{@code System.setProperty}, {@code clearProperty}, {@code getenv},
 * {@code getProperties}, and output/process controls stay denied at the
 * translation pass.
 */
public final class GuestSystem {
    private GuestSystem() {
    }

    /** Host properties safe to answer: runtime identity and separators. */
    private static final Set<String> ALLOWED = Set.of(
            "java.version",
            "java.vendor",
            "java.vm.name",
            "java.vm.version",
            "java.vm.vendor",
            "java.specification.version",
            "java.specification.vendor",
            "java.specification.name",
            "java.class.version",
            "os.name",
            "os.arch",
            "os.version",
            "file.separator",
            "path.separator",
            "line.separator",
            "file.encoding",
            "native.encoding",
            "sun.jnu.encoding",
            "user.language",
            "user.country",
            "user.variant",
            "user.timezone");

    public static String getProperty(String key) {
        return getProperty(key, null);
    }

    /** System property value when allowlisted, else {@code def}. */
    public static String getProperty(String key, String def) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        if (key.equals("java.io.tmpdir")) {
            return "/data/local/tmp";
        }
        if (!ALLOWED.contains(key)) {
            return def;
        }
        String value = System.getProperty(key);
        return value == null ? def : value;
    }

    /** Android applications run without a security manager. */
    @SuppressWarnings("removal")
    public static SecurityManager getSecurityManager() {
        return null;
    }
}
