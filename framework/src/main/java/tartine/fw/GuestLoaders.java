package tartine.fw;

/**
 * Guest class-loader seam for framework APIs that must hand the app's own
 * loader back to it ({@code Bundle.getClassLoader()}, typed parcel reads).
 *
 * <p>The framework module cannot see {@code tartine.guest.GuestClassLoader},
 * so the host publishes the sandboxed facade here before guest launch, like
 * {@link AppFiles} publishes the app-data mount. Unconfigured (framework-only
 * tests) the answer is null, which {@code BaseBundle} treats as "no loader".
 */
public final class GuestLoaders {

    private static volatile ClassLoader loader;

    private GuestLoaders() {
    }

    /** Publishes the launched app's sandboxed class-loader facade. */
    public static void configure(ClassLoader guestLoader) {
        loader = guestLoader;
    }

    /** Test seam: return to the unconfigured default. */
    public static void reset() {
        loader = null;
    }

    /** The app's sandboxed loader, or null when not launched. */
    public static ClassLoader get() {
        return loader;
    }
}
