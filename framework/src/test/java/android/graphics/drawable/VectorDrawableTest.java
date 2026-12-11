package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.util.TypedValue;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.DisplayConfig;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** Static vector inflation, path-data parsing and viewport-mapped drawing. */
class VectorDrawableTest {

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";
    private static final int VECTOR_ID = 0x7F070001;
    private static final int ATTR_WIDTH = 0x01010159;
    private static final int ATTR_HEIGHT = 0x01010155;
    private static final int ATTR_VIEWPORT_WIDTH = 0x01010402;
    private static final int ATTR_VIEWPORT_HEIGHT = 0x01010403;
    private static final int ATTR_FILL_COLOR = 0x01010404;
    private static final int ATTR_PATH_DATA = 0x01010405;
    private static final int ANDROID_WHITE = 0x0106000B;

    private RecordingBackend backend;

    @BeforeEach
    void installFakes() {
        DisplayConfig.reset();
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallFakes() {
        AppResources.install(null);
        GfxBackend.uninstall();
        DisplayConfig.reset();
    }

    @Test
    void closeIconInflatesAndDrawsItsCompactFilledPath() {
        String data = "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 "
                + "10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 "
                + "19,17.59 13.41,12z";
        VectorDrawable drawable = inflateCloseIcon(data);
        assertEquals(24, drawable.getIntrinsicWidth());
        assertEquals(24, drawable.getIntrinsicHeight());

        backend.createSurface(80, 80);
        Canvas canvas = Canvas.tartineCreate(backend.lastSurface.getCanvas());
        drawable.setBounds(2, 3, 50, 27);
        drawable.setAlpha(128);
        drawable.draw(canvas);

        List<String> ops = ((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).ops();
        assertEquals("save", ops.get(0));
        assertEquals("translate(2.0,3.0)", ops.get(1));
        assertEquals("scale(2.0,1.0)", ops.get(2));
        String draw = ops.get(3);
        assertTrue(draw.startsWith("drawPath(verbs=[0, 1, 1, 1, 1, 1, 1, 1,"),
                draw);
        assertTrue(draw.contains(
                "points=[19.0, 6.41, 17.59, 5.0, 12.0, 10.59"));
        assertTrue(draw.contains("13.41, 12.0],fill=WINDING"));
        assertTrue(draw.contains("color=0x80ffffff"));
        assertEquals("restore", ops.get(4));
    }

    @Test
    void tintAppliesAnSrcInColorFilterOverArtworkAlpha() {
        VectorDrawable drawable = VectorDrawable.fromPathData(24, 24, 24, 24,
                0x99FFFFFF, "M0,0L24,0L24,24L0,24z");
        drawable.setBounds(0, 0, 24, 24);
        drawable.setTintList(ColorStateList.valueOf(0x806750A4));
        backend.createSurface(24, 24);
        Canvas canvas = Canvas.tartineCreate(backend.lastSurface.getCanvas());

        drawable.draw(canvas);

        List<String> ops = ((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).ops();
        assertTrue(ops.stream().anyMatch(op -> op.startsWith("drawPath(")
                && op.contains("color=0x99ffffff")
                && op.contains("colorFilter=GfxColorFilter[color=0x806750a4, "
                        + "mode=SRC_IN]")), ops::toString);
    }

    @Test
    void gradientFillColorUsesTheReferencedGradientShader() {
        int gradientId = 0x7F070010;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putDocument(VECTOR_ID, new XmlNode(null, "vector", List.of(
                dimension("width", ATTR_WIDTH, 24),
                dimension("height", ATTR_HEIGHT, 24),
                number("viewportWidth", ATTR_VIEWPORT_WIDTH, 24.0f),
                number("viewportHeight", ATTR_VIEWPORT_HEIGHT, 24.0f)),
                List.of(new XmlNode(null, "path", List.of(
                        new XmlNode.Attribute(ANDROID_NS, "fillColor",
                                ATTR_FILL_COLOR, TypedValue.TYPE_REFERENCE,
                                gradientId, null),
                        new XmlNode.Attribute(ANDROID_NS, "pathData",
                                ATTR_PATH_DATA, TypedValue.TYPE_STRING,
                                0, "M0,0L24,0L24,24L0,24z")), List.of()))));
        host.putValue(gradientId, FakeAppResourceHost.text(
                "res/color/line_gradient.xml"));
        host.putDocument(gradientId, new XmlNode(null, "gradient", List.of(
                number("startX", 0x01010510, 0.0f),
                number("startY", 0x01010511, 0.0f),
                number("endX", 0x01010512, 24.0f),
                number("endY", 0x01010513, 0.0f),
                color("startColor", 0x0101019D, 0xFFFF0000),
                color("endColor", 0x0101019E, 0xFF0000FF)), List.of()));
        AppResources.install(host);
        Resources resources = new Resources();
        VectorDrawable drawable;
        try (XmlResourceParser parser = resources.getXml(VECTOR_ID)) {
            drawable = assertInstanceOf(VectorDrawable.class,
                    Drawable.createFromXml(resources, parser));
        }

        backend.createSurface(24, 24);
        Canvas canvas = Canvas.tartineCreate(backend.lastSurface.getCanvas());
        drawable.setBounds(0, 0, 24, 24);
        drawable.draw(canvas);

        tartine.gfx.GfxPaint paint = ((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).lastPaint;
        tartine.gfx.GfxLinearGradient gradient = assertInstanceOf(
                tartine.gfx.GfxLinearGradient.class, paint.shader);
        assertEquals(0.0f, gradient.x0);
        assertEquals(24.0f, gradient.x1);
        org.junit.jupiter.api.Assertions.assertArrayEquals(
                new int[] {0xFFFF0000, 0xFF0000FF}, gradient.colors);
        assertTrue(((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).ops().stream()
                .anyMatch(op -> op.startsWith("drawPath(")), "gradient path drew");
    }

    @Test
    void relativeMovetoTurnsLaterPairsIntoRelativeLines() {
        android.graphics.Path path = VectorPathParser.parse("M1,2l3,4 2,-1z");

        RectF bounds = new RectF();
        path.computeBounds(bounds);
        assertEquals(new RectF(1.0f, 2.0f, 6.0f, 6.0f), bounds);
    }

    @Test
    void ellipticalArcIsApproximatedByCubicSegments() {
        // Relative semicircle from (10,10) to (20,10), radii 5. In the
        // y-down path space sweep=1 runs clockwise, so the arc bulges up to
        // y=5 and the bounds end at (10,5)-(20,10).
        android.graphics.Path path = VectorPathParser.parse("M10,10a5,5 0 0 1 10,0");

        RectF bounds = new RectF();
        path.computeBounds(bounds);
        assertEquals(10.0f, bounds.left, 0.01f);
        assertEquals(20.0f, bounds.right, 0.01f);
        assertEquals(5.0f, bounds.top, 0.01f);
        assertEquals(10.0f, bounds.bottom, 0.01f);
    }

    @Test
    void packedArcFlagsAndOversizedRadiiParse() {
        // "01" packs both flags with no separator; the 10-unit chord exceeds
        // the 3-unit radii, which the parser must scale up to a semicircle.
        android.graphics.Path path = VectorPathParser.parse("M2,2a3,3 0 0110,0");

        RectF bounds = new RectF();
        path.computeBounds(bounds);
        assertEquals(2.0f, bounds.left, 0.01f);
        assertEquals(12.0f, bounds.right, 0.01f);
        assertEquals(-3.0f, bounds.top, 0.01f);
        assertEquals(2.0f, bounds.bottom, 0.01f);
    }

    @Test
    void rootTintAppliesAsSrcInFilter() {
        XmlNode.Attribute tint = color("tint", 0x01010121, 0xFFFFFFFF);
        XmlNode root = new XmlNode(null, "vector", List.of(
                dimension("width", ATTR_WIDTH, 24),
                dimension("height", ATTR_HEIGHT, 24),
                number("viewportWidth", ATTR_VIEWPORT_WIDTH, 24.0f),
                number("viewportHeight", ATTR_VIEWPORT_HEIGHT, 24.0f),
                tint),
                List.of(path("M0,0L24,0L24,24L0,24z", 0xFF000000)));
        VectorDrawable drawable = prepare(root);

        drawable.setBounds(0, 0, 24, 24);
        backend.createSurface(24, 24);
        drawable.draw(Canvas.tartineCreate(backend.lastSurface.getCanvas()));

        List<String> ops = ((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).ops();
        assertTrue(ops.stream().anyMatch(op -> op.startsWith("drawPath(")
                && op.contains("color=0xff000000")
                && op.contains("colorFilter=GfxColorFilter[color=0xffffffff, "
                        + "mode=SRC_IN]")), ops::toString);
    }

    @Test
    void groupTransformScalesChildPath() {
        XmlNode group = new XmlNode(null, "group", List.of(
                number("scaleX", 0x01010324, 2.0f),
                number("scaleY", 0x01010325, 2.0f)),
                List.of(path("M0,0L1,0L1,1L0,1z", 0xFFFFFFFF)));
        XmlNode root = new XmlNode(null, "vector", List.of(
                dimension("width", ATTR_WIDTH, 24),
                dimension("height", ATTR_HEIGHT, 24),
                number("viewportWidth", ATTR_VIEWPORT_WIDTH, 24.0f),
                number("viewportHeight", ATTR_VIEWPORT_HEIGHT, 24.0f)),
                List.of(group));
        VectorDrawable drawable = prepare(root);

        drawable.setBounds(0, 0, 24, 24);
        backend.createSurface(24, 24);
        drawable.draw(Canvas.tartineCreate(backend.lastSurface.getCanvas()));

        List<String> ops = ((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).ops();
        assertTrue(ops.contains("scale(2.0,2.0)"), ops::toString);
        assertTrue(ops.stream().anyMatch(op -> op.startsWith("drawPath(")),
                ops::toString);
    }

    @Test
    void clipPathClipsFollowingPaths() {
        XmlNode clip = new XmlNode(null, "clip-path", List.of(
                new XmlNode.Attribute(ANDROID_NS, "pathData", ATTR_PATH_DATA,
                        TypedValue.TYPE_STRING, 0, "M0,0L12,0L12,12L0,12z")),
                List.of());
        XmlNode root = new XmlNode(null, "vector", List.of(
                dimension("width", ATTR_WIDTH, 24),
                dimension("height", ATTR_HEIGHT, 24),
                number("viewportWidth", ATTR_VIEWPORT_WIDTH, 24.0f),
                number("viewportHeight", ATTR_VIEWPORT_HEIGHT, 24.0f)),
                List.of(clip, path("M0,0L24,0L24,24L0,24z", 0xFFFFFFFF)));
        VectorDrawable drawable = prepare(root);

        drawable.setBounds(0, 0, 24, 24);
        backend.createSurface(24, 24);
        drawable.draw(Canvas.tartineCreate(backend.lastSurface.getCanvas()));

        List<String> ops = ((RecordingBackend.FakeCanvas)
                backend.lastSurface.getCanvas()).ops();
        assertTrue(ops.stream().anyMatch(op -> op.startsWith("clipPath(")),
                ops::toString);
    }

    private static XmlNode path(String data, int fill) {
        return new XmlNode(null, "path", List.of(
                new XmlNode.Attribute(ANDROID_NS, "fillColor", ATTR_FILL_COLOR,
                        TypedValue.TYPE_INT_COLOR_ARGB8, fill, null),
                new XmlNode.Attribute(ANDROID_NS, "pathData", ATTR_PATH_DATA,
                        TypedValue.TYPE_STRING, 0, data)), List.of());
    }

    private VectorDrawable prepare(XmlNode root) {
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putDocument(VECTOR_ID, root);
        AppResources.install(host);
        Resources resources = new Resources();
        try (XmlResourceParser parser = resources.getXml(VECTOR_ID)) {
            return assertInstanceOf(VectorDrawable.class,
                    Drawable.createFromXml(resources, parser));
        }
    }

    private VectorDrawable inflateCloseIcon(String pathData) {
        XmlNode root = new XmlNode(null, "vector", List.of(
                dimension("width", ATTR_WIDTH, 24),
                dimension("height", ATTR_HEIGHT, 24),
                number("viewportWidth", ATTR_VIEWPORT_WIDTH, 24.0f),
                number("viewportHeight", ATTR_VIEWPORT_HEIGHT, 24.0f)),
                List.of(new XmlNode(null, "path", List.of(
                        new XmlNode.Attribute(ANDROID_NS, "fillColor",
                                ATTR_FILL_COLOR, TypedValue.TYPE_REFERENCE,
                                ANDROID_WHITE, null),
                        new XmlNode.Attribute(ANDROID_NS, "pathData",
                                ATTR_PATH_DATA, TypedValue.TYPE_STRING,
                                0, pathData)), List.of())));
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putDocument(VECTOR_ID, root);
        AppResources.install(host);
        Resources resources = new Resources();
        try (XmlResourceParser parser = resources.getXml(VECTOR_ID)) {
            return assertInstanceOf(VectorDrawable.class,
                    Drawable.createFromXml(resources, parser));
        }
    }

    private static XmlNode.Attribute dimension(String name, int id, int dp) {
        // COMPLEX_RADIX_23p0 is zero, so its bits need no explicit OR.
        int data = (dp << TypedValue.COMPLEX_MANTISSA_SHIFT)
                | TypedValue.COMPLEX_UNIT_DIP;
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_DIMENSION, data, null);
    }

    private static XmlNode.Attribute number(String name, int id, float value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_FLOAT, Float.floatToIntBits(value), null);
    }

    private static XmlNode.Attribute color(String name, int id, int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_INT_COLOR_ARGB8, value, null);
    }
}
