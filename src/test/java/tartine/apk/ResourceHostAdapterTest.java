package tartine.apk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.fw.AppResourceHost;
import tartine.fw.AppResources;
import tartine.fw.ResValue;
import tartine.fw.XmlNode;

/**
 * Tests {@link ResourceHostAdapter} end to end against a fixture APK: the
 * hand-built {@link Fixtures} arsc + AXML drive value resolution, theme
 * lookups, XML parsing and asset access exactly as the installed app would.
 */
class ResourceHostAdapterTest {

    private static final int STYLE_APP = 0x7F010000;
    private static final int STYLE_EMPTY = 0x7F010001;
    private static final int STYLE_NULL_FALLBACK = 0x7F010002;
    private static final int STYLE_NULL_PARENT = 0x7F010003;
    private static final int STYLE_NULL_OVERRIDE = 0x7F010004;
    private static final int STYLE_FRAMEWORK_PARENTED = 0x7F010005;
    private static final int FRAMEWORK_STYLE = 0x01030001;
    private static final int COLOR_PRIMARY = 0x7F020000;
    private static final int COLOR_NIGHT = 0x7F020001;
    private static final int LAYOUT_MAIN = 0x7F030000;
    private static final int DRAWABLE_ICON = 0x7F040000;
    private static final int DRAWABLE_FRAMEWORK_ALIAS = 0x7F040001;
    private static final int ATTR_TEXT = 0x0101014F;
    private static final int ATTR_LAYOUT_WIDTH = 0x010100F4;
    private static final int ATTR_BACKGROUND = 0x01010031;
    private static final int FRAMEWORK_WHITE = 0x0106000B;
    private static final int FRAMEWORK_BACKGROUND_DARK = 0x0106000E;
    private static final int FRAMEWORK_INFO = 0x01080041;

    @TempDir
    Path dir;

    private ApkReader reader;
    private ResourceTable table;
    private ResourceHostAdapter adapter;

    @BeforeEach
    void setUp() throws Exception {
        byte[] arsc = Fixtures.arsc("com.example.test", List.of(
                new Fixtures.ArscType("style", List.of(
                        new Fixtures.ArscEntry("AppTheme", List.of(
                                Fixtures.Row.bag(0, 0, List.of(
                                        Fixtures.MapRow.ref(ATTR_TEXT, COLOR_PRIMARY),
                                        Fixtures.MapRow.ref(ATTR_BACKGROUND,
                                                FRAMEWORK_BACKGROUND_DARK))))),
                        new Fixtures.ArscEntry("EmptyBackground", List.of(
                                Fixtures.Row.bag(0, 0, List.of(
                                        // android:background="@empty": TYPE_NULL
                                        // with DATA_NULL_EMPTY (Material's
                                        // "own your background" sentinel).
                                        Fixtures.MapRow.value(ATTR_BACKGROUND, 0, 1))))),
                        new Fixtures.ArscEntry("NullFallback", List.of(
                                Fixtures.Row.bag(0, 0, List.of(
                                        Fixtures.MapRow.ref(ATTR_TEXT, COLOR_PRIMARY))))),
                        new Fixtures.ArscEntry("NullParent", List.of(
                                Fixtures.Row.bag(0, 0, List.of(
                                        Fixtures.MapRow.ref(ATTR_TEXT, COLOR_PRIMARY))))),
                        new Fixtures.ArscEntry("NullOverride", List.of(
                                Fixtures.Row.bag(0, STYLE_NULL_PARENT, List.of(
                                        Fixtures.MapRow.ref(ATTR_TEXT, 0))))),
                        new Fixtures.ArscEntry("FrameworkParented", List.of(
                                Fixtures.Row.bag(0, FRAMEWORK_STYLE,
                                        List.of()))))),
                new Fixtures.ArscType("color", List.of(
                        new Fixtures.ArscEntry("primary", List.of(
                                Fixtures.Row.typed(0, BinaryXml.TYPE_COLOR_ARGB8,
                                        0xFF00FF00))),
                        new Fixtures.ArscEntry("night", List.of(
                                Fixtures.Row.typed(0, BinaryXml.TYPE_COLOR_ARGB8,
                                        0xFFEEEEEE),
                                Fixtures.Row.night(0, BinaryXml.TYPE_COLOR_ARGB8,
                                        0xFF111111))))),
                new Fixtures.ArscType("layout", List.of(
                        new Fixtures.ArscEntry("main", List.of(
                                Fixtures.Row.file(0, "res/layout/main.xml"))))),
                new Fixtures.ArscType("drawable", List.of(
                        new Fixtures.ArscEntry("icon", List.of(
                                Fixtures.Row.file(160,
                                        "res/drawable-mdpi/icon.png"),
                                Fixtures.Row.file(640,
                                        "res/drawable-xxxhdpi/icon.png"))),
                        new Fixtures.ArscEntry("framework_info", List.of(
                                Fixtures.Row.typed(0, BinaryXml.TYPE_REFERENCE,
                                        FRAMEWORK_INFO)))))));
        byte[] layout = Fixtures.axml(Fixtures.AxNode.leaf("TextView",
                        Fixtures.AxAttr.android("layout_width",
                                BinaryXml.TYPE_DIMENSION, 0x00000001)),
                Map.of("layout_width", ATTR_LAYOUT_WIDTH));
        Path apk = dir.resolve("app.apk");
        Fixtures.zip(apk, Map.of(
                "resources.arsc", arsc,
                "res/layout/main.xml", layout,
                "res/drawable-mdpi/icon.png", new byte[] {1},
                "res/drawable-xxxhdpi/icon.png", new byte[] {2},
                "assets/note.txt", "hi".getBytes(StandardCharsets.UTF_8)));
        reader = ApkReader.open(apk);
        table = ResourceTable.parse(reader.readEntry("resources.arsc"));
        adapter = new ResourceHostAdapter(table, reader,
                ResourceTable.DeviceConfig.any());
    }

    @AfterEach
    void tearDown() throws Exception {
        if (reader != null) {
            reader.close();
        }
    }

    @Test
    void resolvesTypedValues() {
        ResValue color = adapter.value(COLOR_PRIMARY);
        assertNotNull(color);
        assertEquals(BinaryXml.TYPE_COLOR_ARGB8, color.type);
        assertEquals(0xFF00FF00, color.data);
        assertNull(adapter.value(0x7F0200FF));
    }

    @Test
    void nightViewSelectsQualifiedValuesWithoutChangingTheBaseView() {
        assertEquals(0xFFEEEEEE, adapter.value(COLOR_NIGHT).data);
        assertEquals(0xFF111111,
                adapter.forNightMode(true).value(COLOR_NIGHT).data);
        assertEquals(0xFFEEEEEE,
                adapter.forNightMode(true).forNightMode(false)
                        .value(COLOR_NIGHT).data);
        assertEquals(0xFFEEEEEE, adapter.value(COLOR_NIGHT).data);
    }

    @Test
    void selectedConfigurationDensityTravelsWithTheValue() {
        ResourceHostAdapter xxxhdpi = new ResourceHostAdapter(table, reader,
                new ResourceTable.DeviceConfig(640, 35));

        ResValue value = xxxhdpi.value(DRAWABLE_ICON);

        assertNotNull(value);
        assertEquals("res/drawable-xxxhdpi/icon.png", value.string);
        assertEquals(DRAWABLE_ICON, value.sourceId);
        assertEquals(640, value.density);
    }

    @Test
    void resolvesThemedAttributesThroughReferences() {
        ResValue value = adapter.attribute(ATTR_TEXT, new int[] {STYLE_APP});
        assertNotNull(value);
        assertEquals(0xFF00FF00, value.data);
        assertNull(adapter.attribute(0x01010099, new int[] {STYLE_APP}));
        assertNull(adapter.attribute(ATTR_TEXT, new int[0]));
    }

    @Test
    void frameworkStyleParentAnswersThroughTheFrameworkHost() {
        AppResources.installFrameworkHost(new FrameworkStyles());
        try {
            ResValue value = adapter.attribute(ATTR_TEXT,
                    new int[] {STYLE_FRAMEWORK_PARENTED});

            assertNotNull(value);
            assertEquals(BinaryXml.TYPE_INT_DEC, value.type);
            assertEquals(42, value.data);
        } finally {
            AppResources.installFrameworkHost(null);
        }
    }

    /** Minimal framework host answering one platform-style attribute. */
    private static final class FrameworkStyles implements AppResourceHost {
        @Override
        public ResValue value(int resId) {
            return null;
        }

        @Override
        public ResValue attribute(int attrId, int[] styles) {
            return attrId == ATTR_TEXT && styles.length == 1
                    && styles[0] == FRAMEWORK_STYLE
                            ? new ResValue(BinaryXml.TYPE_INT_DEC, 42, null, 0)
                            : null;
        }

        @Override
        public XmlNode xml(int resId) {
            return null;
        }

        @Override
        public List<ResValue> arrayValues(int resId) {
            return null;
        }

        @Override
        public byte[] asset(String path) {
            return null;
        }

        @Override
        public String[] assetList(String dir) {
            return null;
        }

        @Override
        public String resourceName(int resId, int part) {
            return null;
        }

        @Override
        public int identifier(String name, String type, String pkg) {
            return 0;
        }
    }

    @Test
    void frameworkColorsAnswerFromTheSystemBaseline() {
        // android.R.color.white (0x0106000b) is not in the APK table; the
        // android-package baseline answers it as an ARGB8 color value, so
        // androidx's isColorInt() check succeeds instead of hitting a gap.
        ResValue white = adapter.value(FRAMEWORK_WHITE);
        assertNotNull(white);
        assertEquals(BinaryXml.TYPE_COLOR_ARGB8, white.type);
        assertEquals(0xFFFFFFFF, white.data);
        assertEquals(FRAMEWORK_WHITE, white.sourceId);
        // Non-color framework ids stay absent (named-gap boundary).
        assertNull(adapter.value(ATTR_TEXT));
        // App-package misses are untouched by the baseline.
        assertNull(adapter.value(0x7F0200FF));
    }

    @Test
    void frameworkBitmapsAndApkAliasesResolveWithSourceDensity() {
        ResValue direct = adapter.value(FRAMEWORK_INFO);
        assertNotNull(direct);
        assertEquals(BinaryXml.TYPE_STRING, direct.type);
        assertEquals("tartine/framework-bitmaps/drawable-mdpi/"
                + "ic_menu_info_details.png", direct.string);
        assertEquals(FRAMEWORK_INFO, direct.sourceId);
        assertEquals(160, direct.density);

        ResValue alias = adapter.value(DRAWABLE_FRAMEWORK_ALIAS);
        assertNotNull(alias);
        assertEquals(direct.string, alias.string);
        assertEquals(FRAMEWORK_INFO, alias.sourceId);
        assertEquals(160, alias.density);
        assertEquals(240, adapter.value(DRAWABLE_FRAMEWORK_ALIAS, 240).density);

        // An app-owned value still wins over the generated system fallback.
        assertEquals("res/drawable-mdpi/icon.png",
                adapter.value(DRAWABLE_ICON).string);
        assertEquals("res/drawable-xxxhdpi/icon.png",
                adapter.value(DRAWABLE_ICON, 640).string);
        assertNull(adapter.value(0x7F0200FF));
    }

    @Test
    void explicitNullMasksParentAndLowerPrecedenceStyles() {
        // aapt2 encodes @null as TYPE_REFERENCE/0. It is a selected value,
        // not an unresolved attribute: Material 3 uses it to clear a legacy
        // shape overlay inherited from Material Components.
        ResValue value = adapter.attribute(ATTR_TEXT,
                new int[] {STYLE_NULL_FALLBACK, STYLE_NULL_OVERRIDE});

        assertNotNull(value);
        assertEquals(0, value.type);
        assertEquals(0, value.data);
        assertEquals(0, value.sourceId);
    }

    @Test
    void emptyAttributeMaterializesAsNullEmpty() {
        // Material's styles set android:background="@empty" to mean "no
        // app background"; the host must carry that as TYPE_NULL/
        // DATA_NULL_EMPTY so the framework's hasValue reports false.
        ResValue value = adapter.attribute(ATTR_BACKGROUND, new int[] {STYLE_EMPTY});
        assertNotNull(value);
        assertEquals(0, value.type);
        assertEquals(1, value.data);
    }

    @Test
    void themedAttributeFollowsReferenceIntoTheFrameworkBaseline() {
        // App style value -> @android:color/background_dark: the host
        // resolves the indirection through both tables.
        ResValue value = adapter.attribute(ATTR_BACKGROUND, new int[] {STYLE_APP});
        assertNotNull(value);
        assertEquals(BinaryXml.TYPE_COLOR_ARGB8, value.type);
        assertEquals(0xFF000000, value.data);
        assertEquals(FRAMEWORK_BACKGROUND_DARK, value.sourceId);
    }

    @Test
    void parsesLayoutXmlWithAttributeResourceIds() {
        XmlNode root = adapter.xml(LAYOUT_MAIN);
        assertNotNull(root);
        assertEquals("TextView", root.name);
        assertEquals(1, root.attributes.size());
        XmlNode.Attribute attr = root.attributes.get(0);
        assertEquals("layout_width", attr.name);
        assertEquals(ATTR_LAYOUT_WIDTH, attr.resourceId);
        assertEquals(Fixtures.ANDROID_NS, attr.namespace);
    }

    @Test
    void namesAndIdentifiersRoundTrip() {
        assertEquals("layout", adapter.resourceName(LAYOUT_MAIN, 1));
        assertEquals("main", adapter.resourceName(LAYOUT_MAIN, 2));
        assertEquals("com.example.test", adapter.resourceName(LAYOUT_MAIN, 0));
        assertEquals(LAYOUT_MAIN, adapter.identifier("main", "layout",
                "com.example.test"));
        assertEquals(0, adapter.identifier("main", "layout", "other.pkg"));
    }

    @Test
    void assetsAreReadAndListed() {
        assertArrayEquals("hi".getBytes(StandardCharsets.UTF_8),
                adapter.asset("assets/note.txt"));
        assertNull(adapter.asset("assets/missing.txt"));
        assertArrayEquals(new String[] {"note.txt"}, adapter.assetList("assets"));
        assertNull(adapter.assetList("nope"));
    }
}
