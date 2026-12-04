package tartine.guest;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * APK-backed resource lookup for the guest class/resource surface.
 *
 * <p>{@code Class.getResourceAsStream} and the guest class loader read
 * entries from the installed APK, never the host classpath: the runtime
 * configures the APK path at launch and the translator rewrites the resource
 * entry points here. Names are resolved exactly as {@code Class} does — a
 * leading {@code /} is absolute, otherwise the resource is package-relative
 * to the calling class. A missing entry answers {@code null} (the Java
 * contract), never a host fallback.
 */
public final class GuestResources {
    private static volatile Path apk;

    private GuestResources() {
    }

    /** Installs the APK whose entries guest resource lookups read. */
    public static void configure(Path apkPath) {
        apk = apkPath;
    }

    /** Drops the configured APK at shutdown. */
    public static void reset() {
        apk = null;
    }

    /**
     * Reads one APK entry by its exact archive name (no leading slash), or
     * {@code null} when the runtime is unconfigured or the entry is absent.
     */
    public static byte[] read(String entryName) {
        Path path = apk;
        if (path == null || entryName == null) {
            return null;
        }
        String name = entryName.startsWith("/")
                ? entryName.substring(1) : entryName;
        try (ZipFile zip = new ZipFile(path.toFile())) {
            ZipEntry entry = zip.getEntry(name);
            if (entry == null) {
                return null;
            }
            try (InputStream in = zip.getInputStream(entry)) {
                return in.readAllBytes();
            }
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * {@code Class.getResourceAsStream}: the receiver is the calling class,
     * so the translator can turn the instance call into this static bridge
     * without rearranging the operand stack.
     */
    public static InputStream getResourceAsStream(Class<?> caller,
            String name) {
        String path = resolve(caller, name);
        if (path == null) {
            return null;
        }
        byte[] bytes = read(path);
        return bytes == null ? null : new ByteArrayInputStream(bytes);
    }

    /** {@code ClassLoader.getResourceAsStream}: absolute archive name. */
    public static InputStream getResourceAsStream(String name) {
        if (name == null) {
            throw new NullPointerException("name");
        }
        byte[] bytes = read(name);
        return bytes == null ? null : new ByteArrayInputStream(bytes);
    }

    /** AOSP {@code Class.resolveName}: absolute or package-relative. */
    private static String resolve(Class<?> caller, String name) {
        if (name == null) {
            throw new NullPointerException("name");
        }
        if (name.startsWith("/")) {
            return name.substring(1);
        }
        if (caller == null) {
            return null;
        }
        String pkg = caller.getPackageName();
        return pkg.isEmpty() ? name : pkg.replace('.', '/') + "/" + name;
    }
}
