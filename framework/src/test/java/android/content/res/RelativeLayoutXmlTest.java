package android.content.res;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.util.TypedValue;
import android.widget.RelativeLayout.LayoutParams;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.xmlpull.v1.XmlPullParser;
import tartine.fw.XmlNode;

/** Compiled-XML decoding for {@link LayoutParams} relative rules. */
class RelativeLayoutXmlTest {
    @Test
    void xmlAttributesPopulateTheRuleTable() throws Exception {
        XmlResourceParserImpl parser = new XmlResourceParserImpl(new XmlNode(
                null, "TextView", List.of(
                        attr("layout_width", LayoutParams.WRAP_CONTENT),
                        attr("layout_height", LayoutParams.WRAP_CONTENT),
                        attr("layout_toRightOf", 41),
                        attr("layout_below", 42)), List.of()));
        assertEquals(XmlPullParser.START_TAG, parser.next());

        LayoutParams params = new LayoutParams(new Context(), parser);

        assertEquals(41, params.getRules()[LayoutParams.RIGHT_OF]);
        assertEquals(42, params.getRules()[LayoutParams.BELOW]);
    }

    private static XmlNode.Attribute attr(String name, int data) {
        int type = name.equals("layout_toRightOf") || name.equals("layout_below")
                ? TypedValue.TYPE_REFERENCE : TypedValue.TYPE_INT_DEC;
        int id;
        switch (name) {
            case "layout_width":
                id = 0x010100f4;
                break;
            case "layout_height":
                id = 0x010100f5;
                break;
            case "layout_toRightOf":
                id = 0x01010183;
                break;
            case "layout_below":
                id = 0x01010185;
                break;
            default:
                throw new IllegalArgumentException(name);
        }
        return new XmlNode.Attribute(null, name, id, type, data, null);
    }
}
