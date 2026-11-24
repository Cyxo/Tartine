package android.content.res;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.util.StateSet;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xmlpull.v1.XmlPullParser;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;

/**
 * The {@code <selector>} color path Material relies on: an item's
 * {@code android:color="?attr/..."} theme reference resolves against the
 * caller's theme, each item keeps its {@code android:state_*} spec, and the
 * default color follows AOSP's last-match-any rule.
 */
class ColorStateListTest {

    private static final int ATTR_COLOR = 0x010100D0;
    private static final int ATTR_ALPHA = 0x0101031F;

    private static final int ATTR_ON_SURFACE = 0x7F010099;
    private static final int ATTR_ON_PRIMARY = 0x7F01009A;
    private static final int ATTR_PRIMARY = 0x7F01009B;
    private static final int ATTR_ON_CONTAINER = 0x7F01009C;
    private static final int ATTR_ICON_TINT = 0x7F01009D;
    private static final int ATTR_THEME_OVERLAY = 0x7F01009E;
    private static final int THEME_STYLE = 0x7F020001;
    private static final int FILLED_BUTTON_STYLE = 0x7F020002;
    private static final int OUTLINED_BUTTON_STYLE = 0x7F020003;
    private static final int FILLED_BUTTON_OVERLAY = 0x7F020004;
    private static final int OUTLINED_BUTTON_OVERLAY = 0x7F020005;

    private static final int COLOR_CHECKED = 0x7F030001;
    private static final int COLOR_DEFAULT = 0x7F030002;
    private static final int SELECTOR_ID = 0x7F040001;

    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeEach
    void installHost() {
        AppResources.install(host);
    }

    @AfterEach
    void clearHost() {
        AppResources.install(null);
    }

    @Test
    void themeAttributeColorResolvesAgainstTheCallerTheme() {
        host.putStyleAttribute(THEME_STYLE, ATTR_ON_SURFACE,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xFF112233));
        Context context = contextWithTheme(THEME_STYLE);

        ColorStateList list = ColorStateList.createFromXml(
                context.getResources(),
                selector(item(colorAttr(ATTR_ON_SURFACE))),
                context.getTheme());

        assertEquals(0xFF112233, list.getDefaultColor());
    }

    @Test
    void itemStateSpecsSelectTheColorForTheViewState() {
        host.putValue(COLOR_CHECKED, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF00FF00));
        host.putValue(COLOR_DEFAULT, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF0000FF));
        Context context = new Context();

        ColorStateList list = ColorStateList.createFromXml(
                context.getResources(),
                selector(
                        item(state(StateSet.STATE_CHECKED, true),
                                colorRef(COLOR_CHECKED)),
                        item(colorRef(COLOR_DEFAULT))),
                null);

        assertTrue(list.isStateful());
        assertEquals(0xFF00FF00, list.getColorForState(
                new int[] {StateSet.STATE_CHECKED}, 0));
        assertEquals(0xFF0000FF, list.getColorForState(
                StateSet.WILD_CARD, 0));
        assertEquals(0xFF0000FF, list.getDefaultColor());
    }

    @Test
    void negatedStateDoesNotMatchThePresentState() {
        host.putValue(COLOR_DEFAULT, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF123456));
        ColorStateList list = ColorStateList.createFromXml(
                new Context().getResources(),
                selector(
                        item(state(StateSet.STATE_ENABLED, false),
                                colorAttr(ATTR_ON_SURFACE)),
                        item(colorRef(COLOR_DEFAULT))),
                null);

        // The disabled item resolves to 0 (no theme) but still wins only
        // when ENABLED is absent from the state set.
        assertEquals(0, list.getColorForState(StateSet.WILD_CARD, -1));
        assertEquals(0xFF123456, list.getColorForState(
                new int[] {StateSet.STATE_ENABLED}, -1));
    }

    @Test
    void defaultColorIsTheLastMatchAnyItem() {
        ColorStateList list = ColorStateList.createFromXml(
                new Context().getResources(),
                selector(
                        item(colorInt(0xFF111111)),
                        item(state(StateSet.STATE_PRESSED, true),
                                colorInt(0xFF222222)),
                        item(colorInt(0xFF333333))),
                null);

        // AOSP scans backwards for the last empty spec: the trailing item.
        assertEquals(0xFF333333, list.getDefaultColor());
        // AOSP isStateful looks only at the first spec, which is match-any.
        assertFalse(list.isStateful());
    }

    @Test
    void compiledLiteralColorIsNotLost() {
        ColorStateList list = ColorStateList.createFromXml(
                new Context().getResources(),
                selector(item(colorInt(0x80123456))),
                null);

        assertEquals(0x80123456, list.getDefaultColor());
        assertFalse(list.isStateful());
    }

    @Test
    void alphaModulatesTheBaseColorAlpha() {
        // First item is non-empty, so the list is stateful; the alpha
        // multiplies the base channel (AOSP modulateColor).
        ColorStateList list = ColorStateList.createFromXml(
                new Context().getResources(),
                selector(item(
                        state(StateSet.STATE_ENABLED, true),
                        colorInt(0xFF204060),
                        floatAttr("alpha", 0.5f))),
                null);

        assertTrue(list.isStateful());
        int color = list.getColorForState(
                new int[] {StateSet.STATE_ENABLED}, -1);
        assertEquals((0xFF204060 & 0x00FFFFFF) | (128 << 24), color);
    }

    @Test
    void resourceColorStateListParsesTheSelectorDocument() {
        host.putValue(SELECTOR_ID,
                FakeAppResourceHost.text("res/color/state_list.xml"));
        host.putValue(COLOR_DEFAULT, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, 0xFF778899));
        host.putDocument(SELECTOR_ID, new XmlNode(null, "selector",
                List.of(), List.of(item(colorRef(COLOR_DEFAULT)))));

        ColorStateList list = new Context().getResources()
                .getColorStateList(SELECTOR_ID, null);

        assertEquals(0xFF778899, list.getDefaultColor());
    }

    @Test
    void widgetStyleOverlayThemesItsStatefulIconTint() {
        int primary = 0xFF123456;
        int onPrimary = 0xFFFEDCBA;
        int onSurface = 0xFF111213;
        host.putStyleAttribute(THEME_STYLE, ATTR_PRIMARY,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        primary));
        host.putStyleAttribute(THEME_STYLE, ATTR_ON_PRIMARY,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        onPrimary));
        host.putStyleAttribute(THEME_STYLE, ATTR_ON_SURFACE,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        onSurface));
        declareButtonStyle(FILLED_BUTTON_STYLE, FILLED_BUTTON_OVERLAY,
                ATTR_ON_PRIMARY);
        declareButtonStyle(OUTLINED_BUTTON_STYLE, OUTLINED_BUTTON_OVERLAY,
                ATTR_PRIMARY);
        host.putValue(SELECTOR_ID,
                FakeAppResourceHost.text("res/color/icon_tint.xml"));
        host.putDocument(SELECTOR_ID, new XmlNode(null, "selector", List.of(),
                List.of(
                        item(state(StateSet.STATE_ENABLED, true),
                                colorAttr(ATTR_ON_CONTAINER)),
                        item(colorAttr(ATTR_ON_SURFACE)))));
        Context base = contextWithTheme(THEME_STYLE);

        assertStyleIconTint(base, FILLED_BUTTON_STYLE, onPrimary, onSurface);
        assertStyleIconTint(base, OUTLINED_BUTTON_STYLE, primary, onSurface);
    }

    @Test
    void valueOfReturnsOneNonStatefulColor() {
        ColorStateList list = ColorStateList.valueOf(0xFF0A0B0C);

        assertFalse(list.isStateful());
        assertEquals(0xFF0A0B0C, list.getDefaultColor());
        assertEquals(0xFF0A0B0C, list.getColorForState(
                new int[] {StateSet.STATE_PRESSED}, 0));
        assertTrue(list.isOpaque());
    }

    @Test
    void withAlphaKeepsStateSpecsAndReplacesEveryAlpha() {
        ColorStateList list = new ColorStateList(
                new int[][] {new int[] {StateSet.STATE_CHECKED},
                        new int[0]},
                new int[] {0xFF112233, 0xFF445566});

        ColorStateList faded = list.withAlpha(0x80);

        assertTrue(faded.isStateful());
        assertEquals(0x80112233, faded.getColorForState(
                new int[] {StateSet.STATE_CHECKED}, 0));
        assertEquals(0x80445566, faded.getDefaultColor());
        assertFalse(faded.isOpaque());
    }

    private void declareButtonStyle(int styleId, int overlayId,
            int overlayColorAttr) {
        host.putStyleAttribute(styleId, ATTR_ICON_TINT,
                FakeAppResourceHost.reference(SELECTOR_ID));
        host.putStyleAttribute(styleId, ATTR_THEME_OVERLAY,
                FakeAppResourceHost.reference(overlayId));
        host.putStyleAttribute(overlayId, ATTR_ON_CONTAINER,
                FakeAppResourceHost.typed(TypedValue.TYPE_ATTRIBUTE,
                        overlayColorAttr));
    }

    private static void assertStyleIconTint(Context base, int styleId,
            int enabledColor, int disabledColor) {
        TypedArray overlay = base.getTheme().obtainStyledAttributes(styleId,
                new int[] {ATTR_THEME_OVERLAY});
        int overlayId = overlay.getResourceId(0, 0);
        overlay.recycle();
        Context themed = new ContextThemeWrapper(base, overlayId);
        TypedArray attributes = themed.getTheme().obtainStyledAttributes(
                styleId, new int[] {ATTR_ICON_TINT});
        ColorStateList tint = attributes.getColorStateList(0);
        attributes.recycle();

        assertEquals(enabledColor, tint.getColorForState(
                new int[] {StateSet.STATE_ENABLED}, 0));
        assertEquals(enabledColor, tint.getColorForState(
                new int[] {StateSet.STATE_ENABLED, StateSet.STATE_HOVERED}, 0));
        assertEquals(enabledColor, tint.getColorForState(
                new int[] {StateSet.STATE_ENABLED, StateSet.STATE_PRESSED}, 0));
        assertEquals(disabledColor,
                tint.getColorForState(StateSet.WILD_CARD, 0));
    }

    private static Context contextWithTheme(int styleId) {
        Context context = new Context();
        context.getTheme().applyStyle(styleId, true);
        return context;
    }

    private static XmlResourceParserImpl selector(XmlNode... items) {
        XmlResourceParserImpl parser = new XmlResourceParserImpl(
                new XmlNode(null, "selector", List.of(), List.of(items)));
        assertEquals(XmlPullParser.START_TAG, parser.next());
        return parser;
    }

    private static XmlNode item(XmlNode.Attribute... attributes) {
        return new XmlNode(null, "item", List.of(attributes), List.of());
    }

    private static XmlNode.Attribute colorRef(int resId) {
        return new XmlNode.Attribute(null, "color", ATTR_COLOR,
                TypedValue.TYPE_REFERENCE, resId, null);
    }

    private static XmlNode.Attribute colorAttr(int attrId) {
        return new XmlNode.Attribute(null, "color", ATTR_COLOR,
                TypedValue.TYPE_ATTRIBUTE, attrId, null);
    }

    private static XmlNode.Attribute colorInt(int color) {
        return new XmlNode.Attribute(null, "color", ATTR_COLOR,
                TypedValue.TYPE_INT_COLOR_ARGB8, color, null);
    }

    private static XmlNode.Attribute state(int stateId, boolean value) {
        return new XmlNode.Attribute(null, "state", stateId,
                TypedValue.TYPE_INT_BOOLEAN, value ? 1 : 0, null);
    }

    private static XmlNode.Attribute floatAttr(String name, float value) {
        return new XmlNode.Attribute(null, name,
                "alpha".equals(name) ? ATTR_ALPHA : 0,
                TypedValue.TYPE_FLOAT, Float.floatToIntBits(value), null);
    }
}
