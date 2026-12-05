package tartine.guest;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Inert native-library bridge.
 *
 * <p>The desktop host cannot load Android/ARM native libraries (the APK only
 * ships {@code arm64-v8a}/{@code armeabi-v7a} ELF objects, which no desktop
 * JVM can link). Real native support is future work. As a temporary seam,
 * guest {@code System.load}/{@code System.loadLibrary} calls are recorded and
 * treated as successful, so libraries that merely probe their presence can
 * finish initialization. Native methods themselves remain a separate gap:
 * this bridge does not provide their implementations.
 */
public final class GuestNative {

    private static final Set<String> REQUESTED =
            ConcurrentHashMap.newKeySet();

    private GuestNative() {
    }

    /** Records a {@code System.loadLibrary} request as an inert success. */
    public static void loadLibrary(String name) {
        if (name != null) {
            REQUESTED.add(name);
        }
    }

    /** Records a {@code System.load} request as an inert success. */
    public static void load(String filename) {
        if (filename != null) {
            REQUESTED.add(filename);
        }
    }

    /**
     * Native string constants with no pointer or library state involved.
     * Other native strings stay null, matching the temporary zero-value
     * bridge rather than inventing a native implementation.
     */
    public static String stringValue(String owner, String name) {
        if (owner.equals("Lio/realm/internal/Util;")
                && name.equals("nativeGetTablePrefix")) {
            return "class_";
        }
        return null;
    }

    /** The libraries a guest asked to load (a diagnostic seam). */
    public static Set<String> requested() {
        return Set.copyOf(REQUESTED);
    }
}