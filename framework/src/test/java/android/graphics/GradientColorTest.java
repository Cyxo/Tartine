package android.graphics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import android.content.res.GradientColor;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.util.TypedValue;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xmlpull.v1.XmlPullParserException;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;
import tartine.gfx.GfxLinearGradient;
import tartine.gfx.GfxRadialGradient;
import tartine.gfx.GfxShader;
import tartine.gfx.GfxSweepGradient;
import tartine.gfx.GfxTileMode;

/** Gradient resource inflation and its shader description. */
class GradientColorTest {

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";
    private static final int GRADIENT_ID = 0x7F060001;
    private static final int ATTR_START_COLOR = 0x0101019D;
    private static final int ATTR_END_COLOR = 0x0101019E;
    private static final int ATTR_CENTER_COLOR = 0x0101020B;
    private static final int ATTR_TYPE = 0x010101A1;
    private static final int ATTR_GRADIENT_RADIUS = 0x010101A4;
    private static final int ATTR_CENTER_X = 0x010101A2;
    private static final int ATTR_CENTER_Y = 0x010101A3;
    private static final int ATTR_START_X = 0x01010510;
    private static final int ATTR_START_Y = 0x01010511;
    private static final int ATTR_END_X = 0x01010512;
    private static final int ATTR_END_Y = 0x01010513;
    private static final int ATTR_OFFSET = 0x01010514;
    private static final int ATTR_TILE_MODE = 0x01010201;
    private static final int ATTR_ITEM_COLOR = 0x010101A5;

    private FakeAppResourceHost host;

    @BeforeEach
    void installResources() {
        host = new FakeAppResourceHost();
        host.putValue(GRADIENT_ID, FakeAppResourceHost.text(
                "res/color/gradient.xml"));
        AppResources.install(host);
    }

    @AfterEach
    void uninstallResources() {
        AppResources.install(null);
    }

    @Test
    void linearGradientUsesStartAndEndPoints() throws Exception {
        GradientColor gradient = inflate(new XmlNode(null, "gradient",
                List.of(number("startX", ATTR_START_X, 1.0f),
                        number("startY", ATTR_START_Y, 2.0f),
                        number("endX", ATTR_END_X, 21.0f),
                        number("endY", ATTR_END_Y, 22.0f),
                        color("startColor", ATTR_START_COLOR, 0xFFFF0000),
                        color("endColor", ATTR_END_COLOR, 0xFF0000FF)),
                List.of()));

        GfxLinearGradient shader = assertInstanceOf(GfxLinearGradient.class,
                shaderOf(gradient));
        assertEquals(1.0f, shader.x0);
        assertEquals(2.0f, shader.y0);
        assertEquals(21.0f, shader.x1);
        assertEquals(22.0f, shader.y1);
        assertArrayEquals(new int[] {0xFFFF0000, 0xFF0000FF}, shader.colors);
        assertEquals(0xFFFF0000, gradient.getDefaultColor());
    }

    @Test
    void centerColorAddsItsHalfwayStop() throws Exception {
        GradientColor gradient = inflate(new XmlNode(null, "gradient",
                List.of(color("startColor", ATTR_START_COLOR, 0xFF000000),
                        color("centerColor", ATTR_CENTER_COLOR, 0xFF888888),
                        color("endColor", ATTR_END_COLOR, 0xFFFFFFFF)),
                List.of()));

        GfxLinearGradient shader = assertInstanceOf(GfxLinearGradient.class,
                shaderOf(gradient));
        assertArrayEquals(new int[] {0xFF000000, 0xFF888888, 0xFFFFFFFF},
                shader.colors);
        assertArrayEquals(new float[] {0.0f, 0.5f, 1.0f}, shader.positions);
    }

    @Test
    void itemStopsOverrideTheRootColors() throws Exception {
        GradientColor gradient = inflate(new XmlNode(null, "gradient",
                List.of(color("startColor", ATTR_START_COLOR, 0xFF000000),
                        color("endColor", ATTR_END_COLOR, 0xFF000000),
                        integer("type", ATTR_TYPE, 1),
                        number("gradientRadius", ATTR_GRADIENT_RADIUS, 10.0f),
                        number("centerX", ATTR_CENTER_X, 5.0f),
                        number("centerY", ATTR_CENTER_Y, 6.0f),
                        integer("tileMode", ATTR_TILE_MODE, 2)),
                List.of(item(0.2f, 0xFF112233), item(0.9f, 0xFF445566))));

        GfxRadialGradient shader = assertInstanceOf(GfxRadialGradient.class,
                shaderOf(gradient));
        assertEquals(5.0f, shader.centerX);
        assertEquals(6.0f, shader.centerY);
        assertEquals(10.0f, shader.radius);
        assertArrayEquals(new int[] {0xFF112233, 0xFF445566}, shader.colors);
        assertArrayEquals(new float[] {0.2f, 0.9f}, shader.positions);
        assertEquals(GfxTileMode.MIRROR, shader.tileMode);
    }

    @Test
    void sweepGradientUsesTheCenterPoint() throws Exception {
        GradientColor gradient = inflate(new XmlNode(null, "gradient",
                List.of(color("startColor", ATTR_START_COLOR, 0xFF010203),
                        color("endColor", ATTR_END_COLOR, 0xFF040506),
                        integer("type", ATTR_TYPE, 2),
                        number("centerX", ATTR_CENTER_X, 7.0f),
                        number("centerY", ATTR_CENTER_Y, 8.0f)),
                List.of()));

        GfxSweepGradient shader = assertInstanceOf(GfxSweepGradient.class,
                shaderOf(gradient));
        assertEquals(7.0f, shader.centerX);
        assertEquals(8.0f, shader.centerY);
        assertArrayEquals(new int[] {0xFF010203, 0xFF040506}, shader.colors);
    }

    @Test
    void radialGradientRequiresPositiveRadius() {
        XmlNode radial = new XmlNode(null, "gradient",
                List.of(color("startColor", ATTR_START_COLOR, 0xFF000000),
                        color("endColor", ATTR_END_COLOR, 0xFFFFFFFF),
                        integer("type", ATTR_TYPE, 1)),
                List.of());

        assertThrows(XmlPullParserException.class, () -> inflate(radial));
    }

    private static GfxShader shaderOf(GradientColor gradient) {
        Paint paint = new Paint();
        paint.setShader(gradient.getShader());
        return paint.tartineGfx().shader;
    }

    private GradientColor inflate(XmlNode root) throws Exception {
        host.putDocument(GRADIENT_ID, root);
        Resources resources = new Resources();
        try (XmlResourceParser parser = resources.getXml(GRADIENT_ID)) {
            return GradientColor.createFromXml(resources, parser, null);
        }
    }

    private static XmlNode item(float offset, int color) {
        return new XmlNode(null, "item",
                List.of(number("offset", ATTR_OFFSET, offset),
                        color("color", ATTR_ITEM_COLOR, color)),
                List.of());
    }

    private static XmlNode.Attribute color(String name, int id, int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_INT_COLOR_ARGB8, value, null);
    }

    private static XmlNode.Attribute number(String name, int id, float value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_FLOAT, Float.floatToIntBits(value), null);
    }

    private static XmlNode.Attribute integer(String name, int id, int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_INT_DEC, value, null);
    }
}
