package android.os.ext;

import android.os.Build.VERSION_CODES;
import java.util.Map;

/**
 * Extension-SDK capability query for the desktop framework. Tartine has no
 * separately updatable Android extension modules, so every known extension
 * train reports version zero instead of advertising APIs the shell lacks.
 */
public class SdkExtensions {

    public static final int AD_SERVICES = 1_000_000;

    private static final Map<Integer, Integer> ALL_EXTENSIONS = Map.of(
            VERSION_CODES.R, 0,
            VERSION_CODES.S, 0,
            VERSION_CODES.TIRAMISU, 0,
            VERSION_CODES.UPSIDE_DOWN_CAKE, 0,
            VERSION_CODES.VANILLA_ICE_CREAM, 0,
            VERSION_CODES.BAKLAVA, 0,
            AD_SERVICES, 0);

    private SdkExtensions() {
    }

    /** AOSP returns zero for unknown trains at or above R as well. */
    public static int getExtensionVersion(int extension) {
        if (extension < VERSION_CODES.R) {
            throw new IllegalArgumentException(
                    "not a valid extension: " + extension);
        }
        return ALL_EXTENSIONS.getOrDefault(extension, 0);
    }

    public static Map<Integer, Integer> getAllExtensionVersions() {
        return ALL_EXTENSIONS;
    }
}
