package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.Canvas;
import android.util.TypedValue;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxLinearGradient;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxRadialGradient;
import tartine.gfx.GfxSweepGradient;
import tartine.gfx.testing.RecordingBackend;

/** Gradient shader creation from inflated shape drawables. */
class GradientDrawableTest {

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";
    private static final int SHAPE_ID = 0x7F070100;
    private static final int ATTR_SHAPE = 0x0101019A;
    private static final int ATTR_SOLID_COLOR = 0x010101A5;
    private static final int ATTR_START_COLOR = 0x0101019D;
    private static final int ATTR_END_COLOR = 0x0101019E;
    private static final int ATTR_CENTER_COLOR = 0x0101020B;
    private static final int ATTR_ANGLE = 0x010101A0;
    private static final int ATTR_GRADIENT_TYPE = 0x010101A1;
    private static final int ATTR_CENTER_X = 0x010101A2;
    private static final int ATTR_CENTER_Y = 0x010101A3;
    private static final int ATTR_GRADIENT_RADIUS = 0x010101A4;
    private static final int TYPE_INT_DEC = TypedValue.TYPE_INT_DEC;
    private static final int TYPE_COLOR = TypedValue.TYPE_INT_COLOR_ARGB8;

    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        AppResources.install(null);
        GfxBackend.uninstall();
    }

    @Test
    void individualCornerRadiiArePreservedInPath() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(0xFF202020);
        drawable.setCornerRadii(new float[] {
                32, 32, 32, 32, 0, 0, 0, 0
        });
        drawable.setBounds(0, 0, 480, 180);

        try (tartine.gfx.GfxSurface surface =
                backend.createSurface(480, 180)) {
            drawable.draw(Canvas.tartineCreate(surface.getCanvas()));
        }

        assertTrue(backend.calls.stream()
                        .anyMatch(call -> call.startsWith("drawPath(")),
                () -> "expected per-corner path, got " + backend.calls);
    }

    @Test
    void linearGradientWithoutAngleRunsLeftToRight() {
        GradientDrawable drawable = inflateShape(gradient(
                color("startColor", ATTR_START_COLOR, 0xFFFF0000),
                color("endColor", ATTR_END_COLOR, 0xFF0000FF)));

        GfxPaint paint = draw(drawable, 100, 50);

        GfxLinearGradient gradient =
                assertInstanceOf(GfxLinearGradient.class, paint.shader);
        assertEquals(0f, gradient.x0);
        assertEquals(0f, gradient.y0);
        assertEquals(100f, gradient.x1);
        assertEquals(0f, gradient.y1);
        assertArrayEquals(new int[] {0xFFFF0000, 0xFF0000FF},
                gradient.colors);
    }

    @Test
    void linearGradientAngleNinetyRunsBottomToTop() {
        GradientDrawable drawable = inflateShape(gradient(
                color("startColor", ATTR_START_COLOR, 0xFFFF0000),
                color("endColor", ATTR_END_COLOR, 0xFF0000FF),
                number("angle", ATTR_ANGLE, 90.0f)));

        GfxLinearGradient gradient = assertInstanceOf(
                GfxLinearGradient.class, draw(drawable, 100, 50).shader);
        assertEquals(0f, gradient.x0);
        assertEquals(50f, gradient.y0);
        assertEquals(0f, gradient.x1);
        assertEquals(0f, gradient.y1);
    }

    @Test
    void centerColorAddsItsStopAtTheCenterCoordinate() {
        GradientDrawable drawable = inflateShape(gradient(
                color("startColor", ATTR_START_COLOR, 0xFF000000),
                color("centerColor", ATTR_CENTER_COLOR, 0xFF808080),
                color("endColor", ATTR_END_COLOR, 0xFFFFFFFF),
                number("centerX", ATTR_CENTER_X, 0.25f)));

        GfxLinearGradient gradient = assertInstanceOf(
                GfxLinearGradient.class, draw(drawable, 100, 50).shader);
        assertArrayEquals(new int[] {0xFF000000, 0xFF808080, 0xFFFFFFFF},
                gradient.colors);
        assertArrayEquals(new float[] {0f, 0.25f, 1f}, gradient.positions);
    }

    @Test
    void radialGradientUsesCenterAndFractionalRadius() {
        GradientDrawable drawable = inflateShape(gradient(
                color("startColor", ATTR_START_COLOR, 0xFF112233),
                color("endColor", ATTR_END_COLOR, 0xFF445566),
                integer("type", ATTR_GRADIENT_TYPE,
                        GradientDrawable.RADIAL_GRADIENT),
                number("centerX", ATTR_CENTER_X, 0.25f),
                number("centerY", ATTR_CENTER_Y, 0.5f),
                fraction("gradientRadius", ATTR_GRADIENT_RADIUS, 0.5f,
                        TypedValue.COMPLEX_UNIT_FRACTION_PARENT)));

        GfxRadialGradient gradient = assertInstanceOf(
                GfxRadialGradient.class, draw(drawable, 100, 50).shader);
        assertEquals(25f, gradient.centerX);
        assertEquals(25f, gradient.centerY);
        assertEquals(25f, gradient.radius);
        assertArrayEquals(new int[] {0xFF112233, 0xFF445566},
                gradient.colors);
    }

    @Test
    void sweepGradientUsesCenterCoordinates() {
        GradientDrawable drawable = inflateShape(gradient(
                color("startColor", ATTR_START_COLOR, 0xFF010203),
                color("endColor", ATTR_END_COLOR, 0xFF040506),
                integer("type", ATTR_GRADIENT_TYPE,
                        GradientDrawable.SWEEP_GRADIENT)));

        GfxSweepGradient gradient = assertInstanceOf(
                GfxSweepGradient.class, draw(drawable, 100, 50).shader);
        assertEquals(50f, gradient.centerX);
        assertEquals(25f, gradient.centerY);
        assertArrayEquals(new int[] {0xFF010203, 0xFF040506},
                gradient.colors);
    }

    @Test
    void drawableAlphaScalesEveryGradientStop() {
        GradientDrawable drawable = inflateShape(gradient(
                color("startColor", ATTR_START_COLOR, 0xFF102030),
                color("endColor", ATTR_END_COLOR, 0xC0405060)));
        drawable.setAlpha(128);

        GfxLinearGradient gradient = assertInstanceOf(
                GfxLinearGradient.class, draw(drawable, 100, 50).shader);
        assertArrayEquals(new int[] {0x80102030, 0x60405060},
                gradient.colors);
    }

    @Test
    void solidShapeStillPaintsWithoutShader() {
        GradientDrawable drawable = inflateShape(new XmlNode(null, "shape",
                List.of(integer("shape", ATTR_SHAPE,
                        GradientDrawable.RECTANGLE)),
                List.of(new XmlNode(null, "solid", List.of(
                        color("color", ATTR_SOLID_COLOR, 0xFF336699)),
                        List.of()))));

        GfxPaint paint = draw(drawable, 100, 50);

        assertNull(paint.shader);
        assertEquals(0xFF336699, paint.color);
    }

    @Test
    void ovalStrokeIsInsetSoTheWholeRingFitsTheBounds() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setStroke(10, 0xFFFFE41C);

        backend.createSurface(100, 100);
        Canvas canvas = Canvas.tartineCreate(
                backend.lastSurface.getCanvas());
        drawable.setBounds(0, 0, 100, 100);
        drawable.draw(canvas);

        String stroke = backend.calls.stream()
                .filter(call -> call.startsWith("drawRoundRect("))
                .reduce((first, second) -> second)
                .orElse("");
        assertTrue(stroke.startsWith("drawRoundRect(5.0,5.0,95.0,95.0,"),
                "a 10px stroke is inset by half on every side: " + stroke);
    }

    private GfxPaint draw(GradientDrawable drawable, int width, int height) {
        backend.createSurface(width, height);
        Canvas canvas = Canvas.tartineCreate(
                backend.lastSurface.getCanvas());
        drawable.setBounds(0, 0, width, height);
        drawable.draw(canvas);
        return ((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).lastPaint;
    }

    private static GradientDrawable inflateShape(XmlNode root) {
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putDocument(SHAPE_ID, root);
        AppResources.install(host);
        Resources resources = new Resources();
        try (XmlResourceParser parser = resources.getXml(SHAPE_ID)) {
            return assertInstanceOf(GradientDrawable.class,
                    Drawable.createFromXml(resources, parser));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static XmlNode gradient(XmlNode.Attribute... attributes) {
        return new XmlNode(null, "shape",
                List.of(integer("shape", ATTR_SHAPE,
                        GradientDrawable.RECTANGLE)),
                List.of(new XmlNode(null, "gradient", List.of(attributes),
                        List.of())));
    }

    private static XmlNode.Attribute color(String name, int id, int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id, TYPE_COLOR, value,
                null);
    }

    private static XmlNode.Attribute integer(String name, int id, int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id, TYPE_INT_DEC,
                value, null);
    }

    private static XmlNode.Attribute number(String name, int id, float value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_FLOAT, Float.floatToIntBits(value), null);
    }

    private static XmlNode.Attribute fraction(String name, int id, float value,
            int unit) {
        int mantissa = (int) (value * (1 << 23));
        int data = (mantissa << TypedValue.COMPLEX_MANTISSA_SHIFT)
                | (TypedValue.COMPLEX_RADIX_0p23 << TypedValue.COMPLEX_RADIX_SHIFT)
                | unit;
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_FRACTION, data, null);
    }
}
