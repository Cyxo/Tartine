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

    /** Native int results; the default remains the zero-value bridge. */
    public static int intValue(String owner, String name) {
        if (owner.equals("Lio/realm/internal/OsSharedRealm;")
                && name.equals("nativeIsInTransaction")) {
            // The inert backend performs no real write transaction. Let the
            // Java transaction wrapper proceed instead of rejecting every
            // insert after its no-op beginTransaction call.
            return 1;
        }
        return 0;
    }

    /** Native long results, including Realm's empty-query sentinel. */
    public static long longValue(String owner, String name) {
        if (owner.equals("Lio/realm/internal/TableQuery;")
                && name.equals("nativeFind")) {
            // An empty native database has no first row. Returning zero would
            // instead make the Java layer dereference a fabricated row.
            return -1L;
        }
        return 0L;
    }

    /** Native float results; the default remains the zero-value bridge. */
    public static float floatValue(String owner, String name) {
        return 0.0f;
    }

    /** Native double results; the default remains the zero-value bridge. */
    public static double doubleValue(String owner, String name) {
        return 0.0;
    }

    /**
     * Native string constants and validation results. Other native strings
     * stay null, matching the temporary zero-value bridge rather than
     * inventing a native implementation.
     */
    public static String stringValue(String owner, String name) {
        if (owner.equals("Lio/realm/internal/Util;")
                && name.equals("nativeGetTablePrefix")) {
            return "class_";
        }
        if (owner.equals("Lio/realm/internal/TableQuery;")
                && name.equals("nativeValidateQuery")) {
            // The inert query is valid; an empty string is Realm's success
            // answer, while null is interpreted as a validation failure.
            return "";
        }
        return null;
    }

    /**
     * Native reference results. Strings use the constants above; native list
     * creation returns the one-pointer array its Java constructor unpacks.
     * Everything else remains the zero-value null result.
     */
    public static Object referenceValue(String owner, String name,
            String returnType) {
        if (returnType.equals("Ljava/lang/String;")) {
            return stringValue(owner, name);
        }
        if (returnType.equals("[J") && name.equals("nativeCreate")
                && (owner.equals("Lio/realm/internal/OsList;")
                        || owner.equals("Lio/realm/internal/OsMap;")
                        || owner.equals("Lio/realm/internal/OsSet;"))) {
            // [collection pointer, target table pointer (zero when none)].
            return new long[2];
        }
        return null;
    }

    /** The libraries a guest asked to load (a diagnostic seam). */
    public static Set<String> requested() {
        return Set.copyOf(REQUESTED);
    }
}