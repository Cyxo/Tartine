package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.ResValue;
import tartine.fw.XmlNode;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** TextAppearance colors must survive the theme's primary-color fallback. */
class TextViewTextColorTest {

    private static final String NS =
            "http://schemas.android.com/apk/res/android";
    private static final int THEME = 0x7f010001;
    private static final int TEXT_VIEW_STYLE = 0x7f020001;
    private static final int SMALL_APPEARANCE = 0x7f020002;
    private static final int LAYOUT = 0x7f030001;
    private static final int PRIMARY = 0x7f040001;
    private static final int SECONDARY = 0x7f040002;
    private static final int PRIMARY_COLOR = 0xfff3f3f3;
    private static final int SECONDARY_COLOR = 0xffbebebe;

    private static final int ATTR_TEXT_VIEW_STYLE = 0x01010084;
    private static final int ATTR_TEXT_APPEARANCE = 0x01010034;
    private static final int ATTR_TEXT_APPEARANCE_SMALL = 0x01010042;
    private static final int ATTR_TEXT_COLOR = 0x01010098;
    private static final int ATTR_TEXT_COLOR_PRIMARY = 0x01010036;

    private FakeAppResourceHost host;

    @BeforeEach
    void installResources() {
        GfxBackend.uninstall();
        GfxBackend.install(new RecordingBackend());
        host = new FakeAppResourceHost();
        host.putValue(PRIMARY, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, PRIMARY_COLOR));
        host.putValue(SECONDARY, FakeAppResourceHost.typed(
                TypedValue.TYPE_INT_COLOR_ARGB8, SECONDARY_COLOR));
        host.putStyleAttribute(THEME, ATTR_TEXT_COLOR_PRIMARY,
                FakeAppResourceHost.reference(PRIMARY));
        host.putStyleAttribute(SMALL_APPEARANCE, ATTR_TEXT_COLOR,
                FakeAppResourceHost.reference(SECONDARY));
        AppResources.install(host);
    }

    @AfterEach
    void clearResources() {
        GfxBackend.uninstall();
        AppResources.install(null);
    }

    @Test
    void textAppearanceColorIsNotReplacedByThemePrimary() {
        host.putDocument(LAYOUT, new XmlNode(null, "android.widget.TextView",
                List.of(new XmlNode.Attribute(NS, "textAppearance",
                        ATTR_TEXT_APPEARANCE, TypedValue.TYPE_REFERENCE,
                        SMALL_APPEARANCE, null)), List.of()));

        TextView view = (TextView) new LayoutInflater(themedContext())
                .inflate(LAYOUT, null);

        assertEquals(SECONDARY_COLOR, view.getCurrentTextColor(),
                "textAppearanceSmall's secondary color must not become primary");
    }

    @Test
    void defaultTextViewStyleUsesTheSmallAppearanceColor() {
        // AOSP Widget.TextView: textAppearance="?attr/textAppearanceSmall".
        host.putStyleAttribute(THEME, ATTR_TEXT_VIEW_STYLE,
                FakeAppResourceHost.reference(TEXT_VIEW_STYLE));
        host.putStyleAttribute(THEME, ATTR_TEXT_APPEARANCE_SMALL,
                FakeAppResourceHost.reference(SMALL_APPEARANCE));
        host.putStyleAttribute(TEXT_VIEW_STYLE, ATTR_TEXT_APPEARANCE,
                new ResValue(TypedValue.TYPE_ATTRIBUTE,
                        ATTR_TEXT_APPEARANCE_SMALL, null, 0));
        host.putDocument(LAYOUT, new XmlNode(null, "android.widget.TextView",
                List.of(), List.of()));

        TextView view = (TextView) new LayoutInflater(themedContext())
                .inflate(LAYOUT, null);

        assertEquals(SECONDARY_COLOR, view.getCurrentTextColor(),
                "a plain TextView inherits the small appearance's color");
    }

    private static Context themedContext() {
        Context context = new Context();
        context.getTheme().applyStyle(THEME, true);
        return context;
    }
}
