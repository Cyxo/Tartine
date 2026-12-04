package tartine.guest;

import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.ServiceConfigurationError;
import java.util.Set;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import tartine.tx.TranslatedLoader;

/**
 * Guest-safe {@code java.util.ServiceLoader}.
 *
 * <p>Provider declarations are read from the installed APK's
 * {@code META-INF/services/<service>} entries (the same place the Android
 * runtime reads them), and providers are loaded through the guest
 * class loader, so the sandbox still gates every class name. The translator
 * routes every {@code ServiceLoader} call here; a service with no declared
 * providers answers the documented empty result.
 */
public final class GuestServiceLoader implements Iterable<Object> {
    private final Class<?> service;
    private final GuestClassLoader loader;
    private Iterator<Object> findNextIterator;

    private GuestServiceLoader(Class<?> service, GuestClassLoader loader) {
        this.service = service;
        this.loader = loader;
    }

    /**
     * AOSP {@code ServiceLoader.load(Class)}: providers of {@code service}
     * discovered through the thread context (translated) class loader.
     */
    public static GuestServiceLoader load(Class<?> service) {
        if (service == null) {
            throw new NullPointerException("service");
        }
        // AOSP uses the thread context loader; the guest equivalent is the
        // TranslatedLoader, falling back to the service's own guest loader.
        if (Thread.currentThread().getContextClassLoader()
                instanceof TranslatedLoader translated) {
            return new GuestServiceLoader(service,
                    new GuestClassLoader(translated));
        }
        if (service.getClassLoader() instanceof TranslatedLoader translated) {
            return new GuestServiceLoader(service,
                    new GuestClassLoader(translated));
        }
        return new GuestServiceLoader(service, null);
    }

    /**
     * AOSP {@code ServiceLoader.load(Class, ClassLoader)}: the explicit guest
     * loader selects the APK whose provider declarations are read.
     */
    public static GuestServiceLoader load(Class<?> service, Object loader) {
        if (loader == null) {
            return load(service);
        }
        if (service == null) {
            throw new NullPointerException("service");
        }
        if (!(loader instanceof GuestClassLoader guest)) {
            throw new IllegalArgumentException(
                    "Tartine: sandbox denied: ServiceLoader with a host loader");
        }
        return new GuestServiceLoader(service, guest);
    }

    public static GuestServiceLoader loadInstalled(Class<?> service) {
        return load(service);
    }

    @Override
    public Iterator<Object> iterator() {
        List<String> names = providerNames();
        return new Iterator<>() {
            private int index;
            private Object pending;
            private boolean ready;

            @Override
            public boolean hasNext() {
                prepare();
                return ready;
            }

            @Override
            public Object next() {
                prepare();
                if (!ready) {
                    throw new NoSuchElementException();
                }
                Object value = pending;
                pending = null;
                ready = false;
                return value;
            }

            private void prepare() {
                while (!ready && index < names.size()) {
                    pending = instantiate(names.get(index++));
                    ready = true;
                }
            }
        };
    }

    public Stream<?> stream() {
        return StreamSupport.stream(Spliterators.spliteratorUnknownSize(
                iterator(), Spliterator.ORDERED), false);
    }

    public Optional<?> findFirst() {
        Iterator<Object> it = iterator();
        return it.hasNext() ? Optional.of(it.next()) : Optional.empty();
    }

    /** AOSP {@code ServiceLoader.findNext}: the next provider, if any. */
    public Optional<?> findNext() {
        if (findNextIterator == null) {
            findNextIterator = iterator();
        }
        return findNextIterator.hasNext()
                ? Optional.of(findNextIterator.next()) : Optional.empty();
    }

    public void reload() {
        findNextIterator = null;
    }

    private List<String> providerNames() {
        if (loader == null) {
            return Collections.emptyList();
        }
        byte[] bytes = GuestResources.read(
                "META-INF/services/" + service.getName());
        if (bytes == null) {
            return Collections.emptyList();
        }
        Set<String> names = new LinkedHashSet<>();
        for (String line : new String(bytes, StandardCharsets.UTF_8)
                .split("\\R")) {
            int comment = line.indexOf('#');
            String name = (comment >= 0 ? line.substring(0, comment) : line)
                    .trim();
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return new ArrayList<>(names);
    }

    private Object instantiate(String name) {
        try {
            Class<?> provider = Class.forName(name, false, loader);
            if (!service.isAssignableFrom(provider)) {
                throw new ServiceConfigurationError(
                        "Tartine: provider " + name + " is not a "
                        + service.getName());
            }
            Constructor<?> constructor = provider.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ServiceConfigurationError e) {
            throw e;
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new ServiceConfigurationError(
                    "Tartine: cannot instantiate provider " + name, e);
        }
    }
}
