package android.content.res;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.util.TypedValue;
import android.widget.TextView;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xmlpull.v1.XmlPullParser;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;

/**
 * AOSP {@code TextView} applies the {@code android:textAppearance} style
 * before reading the direct attributes. An explicit {@code android:textColor}
 * - on the element or in its {@code style} - must therefore win over the
 * appearance's color. Material buttons depend on this: their layout supplies
 * {@code ?buttonBackgroundTint} as the text color while the style's
 * {@code TextAppearance.Primary} would otherwise paint it white.
 */
class TextViewTextAppearancePrecedenceTest {

    private static final int ATTR_TEXT_APPEARANCE = 0x01010034;
    private static final int ATTR_TEXT_COLOR = 0x01010098;
    private static final int THEME_STYLE = 0x7F010001;
    private static final int ELEMENT_STYLE = 0x7F010002;
    private static final int APPEARANCE_STYLE = 0x7F010003;
    private static final int BLUE = 0xFF3366FF;
    private static final int WHITE = 0xFFFFFFFF;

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
    void explicitTextColorBeatsTheStyleTextAppearance() {
        host.putStyleAttribute(ELEMENT_STYLE, ATTR_TEXT_APPEARANCE,
                FakeAppResourceHost.reference(APPEARANCE_STYLE));
        host.putStyleAttribute(APPEARANCE_STYLE, ATTR_TEXT_COLOR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        WHITE));

        TextView view = new TextView(contextWithTheme(), element(
                new XmlNode.Attribute(null, "style", 0,
                        TypedValue.TYPE_REFERENCE, ELEMENT_STYLE, null),
                new XmlNode.Attribute(null, "textColor", ATTR_TEXT_COLOR,
                        TypedValue.TYPE_INT_COLOR_ARGB8, BLUE, null)), 0);

        assertEquals(BLUE, view.getCurrentTextColor());
    }

    @Test
    void textAppearanceSuppliesTheColorWithoutAnExplicitOne() {
        host.putStyleAttribute(ELEMENT_STYLE, ATTR_TEXT_APPEARANCE,
                FakeAppResourceHost.reference(APPEARANCE_STYLE));
        host.putStyleAttribute(APPEARANCE_STYLE, ATTR_TEXT_COLOR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        WHITE));

        TextView view = new TextView(contextWithTheme(), element(
                new XmlNode.Attribute(null, "style", 0,
                        TypedValue.TYPE_REFERENCE, ELEMENT_STYLE, null)), 0);

        assertEquals(WHITE, view.getCurrentTextColor());
    }

    private static Context contextWithTheme() {
        Context context = new Context();
        context.getTheme().applyStyle(THEME_STYLE, true);
        return context;
    }

    private static XmlResourceParserImpl element(XmlNode.Attribute... attributes) {
        XmlResourceParserImpl parser = new XmlResourceParserImpl(
                new XmlNode(null, "TextView", List.of(attributes), List.of()));
        assertEquals(XmlPullParser.START_TAG, parser.next());
        return parser;
    }
}
