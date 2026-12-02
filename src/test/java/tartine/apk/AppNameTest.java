package tartine.apk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Application-label resolution for the desktop window title. */
class AppNameTest {
    private static final int LABEL_ID = 0x7F010000;

    @TempDir
    Path temp;

    @Test
    void readsLiteralApplicationLabel() throws Exception {
        Path apk = temp.resolve("literal.apk");
        Fixtures.zip(apk, Map.of("AndroidManifest.xml", manifest(
                Fixtures.AxAttr.androidRaw("label", "Literal App",
                        BinaryXml.TYPE_STRING, -1))));

        assertEquals("Literal App", load(apk));
    }

    @Test
    void resolvesStringResourceApplicationLabel() throws Exception {
        Path apk = temp.resolve("resource.apk");
        byte[] resources = Fixtures.arsc("com.example.test", List.of(
                new Fixtures.ArscType("string", List.of(
                        new Fixtures.ArscEntry("app_name", List.of(
                                Fixtures.Row.file(0, "Resource App")))))));
        Fixtures.zip(apk, Map.of(
                "AndroidManifest.xml", manifest(Fixtures.AxAttr.android(
                        "label", BinaryXml.TYPE_REFERENCE, LABEL_ID)),
                "resources.arsc", resources));

        assertEquals("Resource App", load(apk));
    }

    @Test
    void missingOrUnresolvableLabelReturnsNull() throws Exception {
        Path unlabeled = temp.resolve("unlabeled.apk");
        Fixtures.zip(unlabeled, Map.of("AndroidManifest.xml", manifest()));
        assertNull(load(unlabeled));

        Path unresolved = temp.resolve("unresolved.apk");
        Fixtures.zip(unresolved, Map.of("AndroidManifest.xml", manifest(
                Fixtures.AxAttr.android("label",
                        BinaryXml.TYPE_REFERENCE, LABEL_ID))));
        assertNull(load(unresolved));
    }

    private static byte[] manifest(Fixtures.AxAttr... applicationAttributes) {
        return Fixtures.axml(Fixtures.AxNode.node("manifest", List.of(
                Fixtures.AxNode.leaf("application", applicationAttributes)),
                Fixtures.AxAttr.plain("package", "com.example.test")));
    }

    private static String load(Path apk) throws Exception {
        try (ApkReader reader = ApkReader.open(apk)) {
            return AppName.load(reader);
        }
    }
}
