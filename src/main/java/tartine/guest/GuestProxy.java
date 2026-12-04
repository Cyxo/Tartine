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
        return Proxy.newProxyInstance(realLoader(loader), interfaces, handler);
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
