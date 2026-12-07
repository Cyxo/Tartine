package tartine.guest;

import tartine.tx.TranslatedLoader;

/**
 * Guest-side helper for {@code Class.forName} lookups.
 *
 * <p>The translator rewrites the one- and two-argument
 * {@code Class.forName} forms and the three-argument
 * {@code Class.forName(String, boolean, ClassLoader)} to the overloads
 * below. The three-argument loader must be a {@link GuestClassLoader}
 * produced by {@code Class.getClassLoader}; a host loader is refused rather
 * than used, and a {@code null} loader maps to the calling guest class's
 * sandboxed loader. The caller-injecting forms take the calling guest class
 * and apply the sandbox allowlist before resolving the name, with one
 * documented exception: {@code sun.misc.Unsafe} (the allocation primitive
 * serialization frameworks resolve by name) is answered by the host, while
 * direct linkage to it stays denied.
 */
public final class GuestSandbox {
    /**
     * The one host class {@code Class.forName} may resolve outside the
     * sandbox allowlist. It is the allocation primitive serialization
     * frameworks use for classes without a no-arg constructor; the
     * reflection bridge still restricts which members are reachable.
     */
    private static final String UNSAFE_CLASS = "sun.misc.Unsafe";

    private GuestSandbox() {
    }

    /**
     * Translator entry for {@code Context.getClassLoader()}.
     *
     * <p>The framework's {@code android.content.Context} is host code, so the
     * loader it could answer would be the host application loader, not the
     * guest one. The translator therefore drops the receiver and answers the
     * calling guest class's sandboxed loader instead: the thread the
     * translated call runs on carries the {@link TranslatedLoader} it was
     * loaded by, and wrapping it in {@link GuestClassLoader} keeps the value
     * assignable where translated signatures expect a {@code ClassLoader}
     * while every lookup stays behind the guest allowlist.
     */
    public static GuestClassLoader classLoader() {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (!(loader instanceof TranslatedLoader translated)) {
            throw new SandboxDenied("Tartine: sandbox denied: "
                    + "Context.getClassLoader outside the guest loader");
        }
        return new GuestClassLoader(translated);
    }

    /**
     * Host seam for the launch pipeline: wraps the installed guest loader in
     * its facade so the framework can hand it back to guest code
     * ({@code GuestLoaders}). Unlike {@link #classLoader()} this takes the
     * loader explicitly, so it also works on the host's launch thread.
     */
    public static GuestClassLoader classLoaderOf(ClassLoader loader) {
        if (!(loader instanceof TranslatedLoader translated)) {
            throw new SandboxDenied("Tartine: sandbox denied: not a guest "
                    + "loader: " + loader);
        }
        return new GuestClassLoader(translated);
    }

    /** Mirrors {@code Class.forName}; only the guest loader is accepted. */
    public static Class<?> forName(String name, boolean initialize,
            Object loader) throws ClassNotFoundException {
        if (name == null) {
            throw new NullPointerException("name");
        }
        if (!(loader instanceof GuestClassLoader guest)) {
            throw new ClassNotFoundException(
                    "Tartine: sandbox denied: Class.forName with a host loader");
        }
        return Class.forName(name, initialize, guest);
    }

    /**
     * Translator entry for {@code Class.forName(String, boolean, loader)}.
     * A {@code null} loader means "the caller's loader" on Android; here it
     * maps to the calling guest class's sandboxed loader rather than the
     * bootstrap loader, so the name stays behind the allowlist.
     */
    public static Class<?> forName(String name, boolean initialize,
            Object loader, Class<?> caller) throws ClassNotFoundException {
        if (loader == null) {
            return forName(name, initialize, caller);
        }
        return forName(name, initialize, loader);
    }

    public static Class<?> forName(String name, Class<?> caller)
            throws ClassNotFoundException {
        return forName(name, true, caller);
    }

    /** Resolves within the calling guest class's sandboxed loader. */
    public static Class<?> forName(String name, boolean initialize,
            Class<?> caller) throws ClassNotFoundException {
        if (name == null) {
            throw new NullPointerException("name");
        }
        if (caller == null) {
            throw new ClassNotFoundException(
                    "Tartine: sandbox denied: Class.forName without a caller");
        }
        if (!(caller.getClassLoader() instanceof TranslatedLoader loader)) {
            throw new ClassNotFoundException(
                    "Tartine: sandbox denied: Class.forName outside the guest loader");
        }
        if (name.equals(UNSAFE_CLASS)) {
            // Gson's UnsafeAllocator resolves this one host class by name to
            // allocate guest model classes that have no no-arg constructor
            // (Kotlin data classes). Direct linkage to Unsafe stays denied;
            // GuestReflect exposes only the singleton and allocateInstance,
            // and refuses any target outside the guest/framework universe.
            return Class.forName(name, initialize,
                    GuestSandbox.class.getClassLoader());
        }
        // Gate first, then let Class.forName initialize through the same
        // loader (its loadClass is linkage-only and unfiltered).
        loader.loadGuestClass(name);
        return Class.forName(name, initialize, loader);
    }
}
