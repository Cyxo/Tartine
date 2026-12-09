package android.content.res;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xmlpull.v1.XmlPullParser;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;

/**
 * The platform {@code Widget.Button} style supplies
 * {@code android:gravity=center}. Its bag lives in the {@code android}
 * package, which an installed APK does not carry, so {@code Button} applies
 * that default itself - but only while the app's own style chain stays silent
 * about gravity.
 */
class ButtonPlatformGravityTest {

    private static final int ATTR_GRAVITY = 0x010100AF;
    private static final int ELEMENT_STYLE = 0x7F010002;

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
    void buttonWithoutAnyGravityStyleIsCentered() {
        assertEquals(Gravity.CENTER, new Button(new Context()).getGravity());
        assertEquals(Gravity.CENTER,
                new Button(new Context(), element()).getGravity());
    }

    @Test
    void elementGravityStillWinsOverThePlatformDefault() {
        Button button = new Button(new Context(), element(
                new XmlNode.Attribute(null, "gravity", ATTR_GRAVITY,
                        TypedValue.TYPE_INT_HEX, Gravity.BOTTOM | Gravity.RIGHT,
                        null)));

        assertEquals(Gravity.BOTTOM | Gravity.RIGHT, button.getGravity());
    }

    @Test
    void styleGravityStillWinsOverThePlatformDefault() {
        host.putStyleAttribute(ELEMENT_STYLE, ATTR_GRAVITY,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_HEX,
                        Gravity.BOTTOM));

        Button button = new Button(new Context(), element(
                new XmlNode.Attribute(null, "style", 0,
                        TypedValue.TYPE_REFERENCE, ELEMENT_STYLE, null)));

        assertEquals(Gravity.BOTTOM, button.getGravity());
    }

    private static XmlResourceParserImpl element(XmlNode.Attribute... attributes) {
        XmlResourceParserImpl parser = new XmlResourceParserImpl(
                new XmlNode(null, "Button", List.of(attributes), List.of()));
        assertEquals(XmlPullParser.START_TAG, parser.next());
        return parser;
    }
}
