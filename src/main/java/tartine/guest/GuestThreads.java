package tartine.guest;

import tartine.tx.TranslatedLoader;

/**
 * {@code java.lang.Thread} context-classloader bridge. Guest code (Kotlinx
 * coroutines above all) saves and restores context loaders on its worker
 * threads. The raw host loader must never leak into guest frames, so the
 * getter answers the guest-safe {@link GuestClassLoader} facade and the
 * setter only accepts loaders that facade already proved guest-safe.
 */
public final class GuestThreads {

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
}
