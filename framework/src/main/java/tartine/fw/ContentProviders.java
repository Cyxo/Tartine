package tartine.fw;

import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Installed-app {@code <provider>} table. The host parses the manifest
 * before guest code launches and installs every main-process declaration
 * here; {@code PackageManager#getProviderInfo} answers from it and
 * {@code Main} instantiates the providers before {@code Application.onCreate}
 * (AOSP ActivityThread.handleBindApplication order). Providers scoped to a
 * private {@code android:process} are not part of the main process and are
 * excluded by the host.
 *
 * <p>Tests and framework-only runs see an empty table.
 */
public final class ContentProviders {

    /** One manifest {@code <provider>} declaration. */
    public static final class Entry {
        /** Fully-qualified provider class name. */
        public final String name;
        /** Raw {@code android:authorities} value (comma separated). */
        public final String authorities;
        public final boolean exported;
        /** AOSP provider init order (higher starts first). */
        public final int initOrder;
        /** The provider's {@code <meta-data>} bundle, or null. */
        public final Bundle metaData;
        /** {@code android:grantUriPermissions}; AndroidX FileProvider
         * requires it on attach. */
        public final boolean grantUriPermissions;
        /** {@code android:readPermission}, or null. */
        public final String readPermission;
        /** {@code android:writePermission}, or null. */
        public final String writePermission;

        public Entry(String providerName, String providerAuthorities,
                boolean providerExported, int providerInitOrder,
                Bundle providerMetaData, boolean providerGrantUriPermissions,
                String providerReadPermission, String providerWritePermission) {
            name = providerName;
            authorities = providerAuthorities;
            exported = providerExported;
            initOrder = providerInitOrder;
            metaData = providerMetaData;
            grantUriPermissions = providerGrantUriPermissions;
            readPermission = providerReadPermission;
            writePermission = providerWritePermission;
        }
    }

    /** AOSP sProviderInitOrderSorter: higher initOrder first, stable. */
    private static final Comparator<Entry> INIT_ORDER =
            (a, b) -> Integer.compare(b.initOrder, a.initOrder);

    private static volatile List<Entry> entries = List.of();

    private ContentProviders() {
    }

    /** Installs the launched app's main-process providers. */
    public static void install(List<Entry> declared) {
        List<Entry> sorted = declared == null
                ? new ArrayList<>() : new ArrayList<>(declared);
        sorted.sort(INIT_ORDER);
        entries = List.copyOf(sorted);
    }

    /** Test seam: return to the unattached default (no providers). */
    public static void reset() {
        entries = List.of();
    }

    /** Declared providers in AOSP creation order. */
    public static List<Entry> entries() {
        return entries;
    }

    /**
     * Materialises the record for a declared provider (host creation path,
     * where the provider always receives its metadata).
     */
    public static ProviderInfo info(Entry entry) {
        ProviderInfo info = new ProviderInfo();
        info.name = entry.name;
        info.packageName = PackageConfig.packageName();
        info.authority = entry.authorities;
        info.exported = entry.exported;
        info.enabled = true;
        info.initOrder = entry.initOrder;
        info.metaData = entry.metaData;
        info.grantUriPermissions = entry.grantUriPermissions;
        info.readPermission = entry.readPermission;
        info.writePermission = entry.writePermission;
        return info;
    }

    /**
     * AOSP PackageManager.getProviderInfo: the declared provider record for
     * {@code name}, or null when the app declares none by that class name.
     * {@code metaData} is only populated when {@code GET_META_DATA} is
     * requested, matching the platform's lazy metadata contract.
     */
    public static ProviderInfo providerInfo(ComponentName name, int flags) {
        if (name == null) {
            return null;
        }
        for (Entry entry : entries) {
            if (!entry.name.equals(name.getClassName())) {
                continue;
            }
            ProviderInfo info = info(entry);
            info.packageName = name.getPackageName();
            if ((flags & PackageManager.GET_META_DATA) == 0) {
                info.metaData = null;
            }
            return info;
        }
        return null;
    }

    /**
     * AOSP PackageManager.resolveContentProvider: the declared provider
     * serving {@code authority}, or null. Manifest authorities may be a
     * semicolon/comma separated list; each one resolves to the same record.
     */
    public static ProviderInfo resolveProvider(String authority, int flags) {
        if (authority == null) {
            return null;
        }
        for (Entry entry : entries) {
            if (entry.authorities == null) {
                continue;
            }
            for (String declared : entry.authorities.split("[;,]")) {
                if (!declared.trim().equals(authority)) {
                    continue;
                }
                ProviderInfo info = info(entry);
                if ((flags & PackageManager.GET_META_DATA) == 0) {
                    info.metaData = null;
                }
                return info;
            }
        }
        return null;
    }
}
