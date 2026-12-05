package tartine.guest;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

/**
 * {@code java.lang.reflect.Proxy} bridge for guest code (Retrofit builds its
 * API services this way). Android supports dynamic proxies, so the sandbox
 * exposes them too; the only host-specific work is the class loader: guest
 * code holds the {@link GuestClassLoader} facade, which cannot define
 * classes, while the JDK's proxy generator needs the real
 * {@code TranslatedLoader} that owns the guest interfaces.
 *
 * <p>The generated proxy class implements the guest interfaces directly and
 * dispatches to the guest {@link InvocationHandler}; no bytecode is written
 * by Tartine, so the proxy's behavior is the JDK's, matching ART's.
 */
public final class GuestProxy {

    private GuestProxy() {
    }

    /** AOSP {@code Proxy.newProxyInstance} with the guest loader unwrapped. */
    public static Object newProxyInstance(ClassLoader loader,
            Class<?>[] interfaces, InvocationHandler handler) {
        return Proxy.newProxyInstance(realLoader(loader), interfaces,
                reporting(handler));
    }

    /**
     * Keeps a guest service failure visible: a Retrofit/OkHttp setup error
     * otherwise surfaces only as the app's generic request-failed callback,
     * hiding which framework gap caused it.
     */
    // The cause walk compares identity on purpose (a self-caused throwable
    // must end the walk), not value equality.
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private static InvocationHandler reporting(InvocationHandler handler) {
        if (handler == null) {
            return null;
        }
        java.util.logging.Logger log = java.util.logging.Logger.getLogger(
                GuestProxy.class.getName());
        return (proxy, method, args) -> {
            try {
                return handler.invoke(proxy, method, args);
            } catch (Throwable failure) {
                log.info("proxy: " + method.getDeclaringClass().getName() + "."
                        + method.getName() + " failed: " + failure);
                for (Throwable cause = failure, previous = null;
                        cause != null && cause != previous;
                        previous = cause, cause = cause.getCause()) {
                    log.info("  caused by " + cause);
                    int depth = 16;
                    for (StackTraceElement frame : cause.getStackTrace()) {
                        log.info("    at " + frame);
                        if (--depth <= 0) {
                            break;
                        }
                    }
                }
                throw failure;
            }
        };
    }

    /** AOSP {@code Proxy.getProxyClass} with the guest loader unwrapped. */
    public static Class<?> getProxyClass(ClassLoader loader,
            Class<?>[] interfaces) {
        return Proxy.getProxyClass(realLoader(loader), interfaces);
    }

    private static ClassLoader realLoader(ClassLoader loader) {
        if (loader instanceof GuestClassLoader guest) {
            return guest.tartineLoader();
        }
        return loader;
    }
}
