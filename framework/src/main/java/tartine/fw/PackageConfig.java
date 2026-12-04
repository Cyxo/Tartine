package tartine.fw;

import android.os.Bundle;

/**
 * Installed-app metadata seam. The host reads the manifest before guest code
 * launches (package name, target SDK, application flags) and installs it here;
 * {@code android.content.Context#getApplicationInfo} materialises the
 * framework's {@code ApplicationInfo} from these values. Tests and
 * framework-only runs see the pre-launch defaults (empty package, API 1, no
 * flags), matching a context that was never attached to an app.
 */
public final class PackageConfig {

    private static volatile String packageName = "";
    private static volatile int targetSdkVersion = 1;
    private static volatile int applicationFlags;
    private static volatile Bundle metaData;
    private static volatile long versionCode;
    private static volatile String versionName = "";

    private PackageConfig() {
    }

    /**
     * Installs the launched app's manifest values. A null package name is
     * treated as empty; the target SDK is clamped to at least API 1.
     */
    public static void install(String appPackage, int appTargetSdk,
            int flags) {
        packageName = appPackage == null ? "" : appPackage;
        targetSdkVersion = Math.max(1, appTargetSdk);
        applicationFlags = flags;
    }

    /** Installs the manifest {@code <meta-data>} bundle (null when absent). */
    public static void installMetadata(Bundle applicationMetaData) {
        metaData = applicationMetaData;
    }

    /** Installs the manifest version code/name for PackageInfo answers. */
    public static void installVersion(long appVersionCode, String appVersionName) {
        versionCode = appVersionCode;
        versionName = appVersionName == null ? "" : appVersionName;
    }

    /** Test seam: return to the unattached-context defaults. */
    public static void reset() {
        packageName = "";
        targetSdkVersion = 1;
        applicationFlags = 0;
        metaData = null;
        versionCode = 0;
        versionName = "";
    }

    public static String packageName() {
        return packageName;
    }

    public static int targetSdkVersion() {
        return targetSdkVersion;
    }

    public static int applicationFlags() {
        return applicationFlags;
    }

    /** Manifest {@code <meta-data>} values, or null when none were declared. */
    public static Bundle metaData() {
        return metaData;
    }

    /** Manifest {@code android:versionCode} (0 when undeclared). */
    public static long versionCode() {
        return versionCode;
    }

    /** Manifest {@code android:versionName} (empty when undeclared). */
    public static String versionName() {
        return versionName;
    }
}
