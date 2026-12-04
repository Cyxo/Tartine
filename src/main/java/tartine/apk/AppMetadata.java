package tartine.apk;

import android.os.Bundle;
import java.io.IOException;
import tartine.fw.ResValue;

/**
 * Reads the manifest {@code <application><meta-data>} declarations into the
 * {@code ApplicationInfo.metaData} bundle. String, integer and boolean values
 * map onto their typed Bundle entries; resource references resolve through
 * {@code resources.arsc} (Google Play Services reads its
 * {@code com.google.android.gms.version} integer this way). Value kinds the
 * framework Bundle cannot hold yet (float, dimension, fraction) are skipped.
 */
public final class AppMetadata {

    private AppMetadata() {
    }

    /** The declared meta-data, or null when the application declares none. */
    public static Bundle load(ApkReader apk) throws IOException {
        BinaryXml.Element application = apk.manifest().child("application");
        return application == null ? null : load(apk, application);
    }

    /**
     * The {@code <meta-data>} children of {@code parent} (an application or a
     * manifest component such as a provider), or null when it declares none.
     */
    public static Bundle load(ApkReader apk, BinaryXml.Element parent)
            throws IOException {
        if (parent == null) {
            return null;
        }
        Bundle bundle = null;
        ResourceHostAdapter resources = null;
        for (BinaryXml.Element child : parent.children) {
            if (!"meta-data".equals(child.name)) {
                continue;
            }
            String name = child.attr("name");
            if (name == null || name.isEmpty()) {
                continue;
            }
            BinaryXml.Attribute value = child.typed("value");
            BinaryXml.Attribute resource = child.typed("resource");
            if (value == null && resource == null) {
                continue;
            }
            if (bundle == null) {
                bundle = new Bundle();
            }
            if (value == null) {
                // android:resource carries the reference itself, untyped.
                bundle.putInt(name, resource.data);
            } else if (value.dataType == BinaryXml.TYPE_REFERENCE) {
                if (resources == null) {
                    resources = resources(apk);
                }
                putReference(bundle, name, resources, value.data);
            } else {
                putTyped(bundle, name, value.dataType, value.data, value.value);
            }
        }
        return bundle;
    }

    /** A resource-reference value, or the raw id when it cannot resolve. */
    private static void putReference(Bundle bundle, String name,
            ResourceHostAdapter resources, int reference) {
        ResValue value = null;
        if (resources != null && reference != 0) {
            try {
                value = resources.value(reference);
            } catch (RuntimeException e) {
                value = null;
            }
        }
        if (value == null) {
            bundle.putInt(name, reference);
            return;
        }
        putTyped(bundle, name, value.type, value.data, value.string);
    }

    private static void putTyped(Bundle bundle, String name, int type,
            int data, String text) {
        switch (type) {
            case BinaryXml.TYPE_STRING:
                bundle.putString(name, text);
                break;
            case BinaryXml.TYPE_INT_BOOLEAN:
                bundle.putBoolean(name, data != 0);
                break;
            case BinaryXml.TYPE_INT_DEC:
            case BinaryXml.TYPE_INT_HEX:
                bundle.putInt(name, data);
                break;
            default:
                break; // no float/dimension/fraction lanes in Bundle yet
        }
    }

    /** The app's resource table, or null when it is absent/unreadable. */
    private static ResourceHostAdapter resources(ApkReader apk) {
        if (!apk.hasResources()) {
            return null;
        }
        try {
            return new ResourceHostAdapter(ResourceTable.parse(
                    apk.readEntry("resources.arsc")), apk,
                    ResourceTable.DeviceConfig.any());
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
