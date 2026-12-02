package tartine.apk;

import java.io.IOException;
import tartine.fw.ResValue;

/** Resolves the display name an APK declares for its application. */
public final class AppName {
    private AppName() {
    }

    /**
     * The manifest's {@code application android:label}, following a string
     * resource reference through {@code resources.arsc} when necessary.
     * Returns {@code null} when the label is absent, blank or unresolvable.
     */
    public static String load(ApkReader apk) throws IOException {
        BinaryXml.Element application = apk.manifest().child("application");
        if (application == null) {
            return null;
        }
        BinaryXml.Attribute label = application.typed("label");
        if (label == null) {
            return null;
        }
        if (label.dataType == BinaryXml.TYPE_REFERENCE) {
            return resourceLabel(apk, label.data);
        }
        return nonBlank(label.value);
    }

    /** A referenced string label, or null when its table cannot answer it. */
    private static String resourceLabel(ApkReader apk, int reference) {
        if (reference == 0 || !apk.hasResources()) {
            return null;
        }
        try {
            ResourceTable table = ResourceTable.parse(
                    apk.readEntry("resources.arsc"));
            ResourceHostAdapter host = new ResourceHostAdapter(table, apk,
                    ResourceTable.DeviceConfig.any());
            ResValue value = host.value(reference);
            return value != null && value.type == BinaryXml.TYPE_STRING
                    ? nonBlank(value.string) : null;
        } catch (IOException | RuntimeException error) {
            return null;
        }
    }

    private static String nonBlank(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
