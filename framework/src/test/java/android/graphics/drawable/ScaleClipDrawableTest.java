package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.TypedValue;
import android.view.Gravity;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/**
 * {@code <scale>} and {@code <clip>} drawable XML and the
 * {@link DrawableWrapper} inflation seam they share.
 */
class ScaleClipDrawableTest {

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";
    private static final int SCALE_ID = 0x7F070400;
    private static final int CLIP_ID = 0x7F070401;
    private static final int SHAPE_ID = 0x7F070402;
    private static final int ATTR_DRAWABLE = 0x01010199;
    private static final int ATTR_SCALE_WIDTH = 0x010101FC;
    private static final int ATTR_SCALE_HEIGHT = 0x010101FD;
    private static final int ATTR_SCALE_GRAVITY = 0x010101FE;
    private static final int ATTR_LEVEL = 0x01010500;
    private static final int ATTR_CLIP_ORIENTATION = 0x0101020A;
    private static final int ATTR_GRAVITY = 0x010100AF;
    private static final int ATTR_SOLID_COLOR = 0x010101A5;
    private static final int THEME_STYLE = 0x7F020010;
    private static final int THEME_SHAPE_ATTR = 0x7F010020;
    private static final int THEME_COLOR_ATTR = 0x7F010021;

    private RecordingBackend backend;
    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
        AppResources.install(host);
    }

    @AfterEach
    void uninstallBackend() {
        AppResources.install(null);
        GfxBackend.uninstall();
    }

    @Test
    void scaleDrawableScalesAndPositionsItsChildFromLevel() {
        ProbeDrawable child = new ProbeDrawable(PixelFormat.OPAQUE);
        ScaleDrawable scale = new ScaleDrawable(child, Gravity.CENTER, 1.0f, 1.0f);
        scale.setBounds(0, 0, 100, 100);

        scale.setLevel(5000);
        assertEquals(5000, child.level);
        assertEquals(new Rect(25, 25, 75, 75), child.getBounds());
        assertEquals(PixelFormat.TRANSLUCENT, scale.getOpacity());

        scale.draw(new Canvas());
        assertEquals(1, child.draws);
        assertEquals(new Rect(25, 25, 75, 75), child.drawnBounds);

        scale.setLevel(10000);
        assertEquals(new Rect(0, 0, 100, 100), child.getBounds());
        assertEquals(PixelFormat.OPAQUE, scale.getOpacity());

        scale.setLevel(0);
        assertEquals(PixelFormat.TRANSPARENT, scale.getOpacity());
        scale.draw(new Canvas());
        assertEquals(1, child.draws,
                "level 0 skips drawing the wrapped drawable");
    }

    @Test
    void scaleDrawableInflatesPercentStringsAndLevel() {
        host.putValue(SHAPE_ID, FakeAppResourceHost.text(
                "res/drawable/scale_shape.xml"));
        host.putDocument(SHAPE_ID, solidShape(0xFF112233));
        host.putDocument(SCALE_ID, new XmlNode(null, "scale", List.of(
                ref("drawable", ATTR_DRAWABLE, SHAPE_ID),
                string("scaleWidth", ATTR_SCALE_WIDTH, "50%"),
                string("scaleHeight", ATTR_SCALE_HEIGHT, "50%"),
                number("scaleGravity", ATTR_SCALE_GRAVITY, Gravity.CENTER),
                number("level", ATTR_LEVEL, 5000)), List.of()));

        Resources resources = new Resources();
        ScaleDrawable scale = inflateScale(resources, null);

        assertInstanceOf(GradientDrawable.class, scale.getDrawable());
        scale.setBounds(0, 0, 100, 100);
        Rect expected = new Rect();
        Gravity.apply(Gravity.CENTER, 75, 75, new Rect(0, 0, 100, 100),
                expected, 0);
        assertEquals(expected, scale.getDrawable().getBounds());
    }

    @Test
    void scaleDrawableInflatesFractionAndThemedDrawableAttributes() {
        host.putValue(SHAPE_ID, FakeAppResourceHost.text(
                "res/drawable/scale_shape.xml"));
        host.putDocument(SHAPE_ID, solidShape(0xFF445566));
        host.putStyleAttribute(THEME_STYLE, THEME_SHAPE_ATTR,
                FakeAppResourceHost.reference(SHAPE_ID));
        host.putDocument(SCALE_ID, new XmlNode(null, "scale", List.of(
                new XmlNode.Attribute(ANDROID_NS, "drawable", ATTR_DRAWABLE,
                        TypedValue.TYPE_ATTRIBUTE, THEME_SHAPE_ATTR, null),
                fraction("scaleWidth", ATTR_SCALE_WIDTH, 0.5f),
                fraction("scaleHeight", ATTR_SCALE_HEIGHT, 0.5f),
                number("scaleGravity", ATTR_SCALE_GRAVITY, Gravity.CENTER),
                number("level", ATTR_LEVEL, 5000)), List.of()));
        Context context = themedContext();

        ScaleDrawable scale = inflateScale(context.getResources(),
                context.getTheme());

        assertInstanceOf(GradientDrawable.class, scale.getDrawable());
        scale.setBounds(0, 0, 100, 100);
        Rect expected = new Rect();
        Gravity.apply(Gravity.CENTER, 75, 75, new Rect(0, 0, 100, 100),
                expected, 0);
        assertEquals(expected, scale.getDrawable().getBounds());
    }

    @Test
    void wrapperInflatesInlineChildAndThemedColor() {
        host.putDocument(SCALE_ID, new XmlNode(null, "scale", List.of(
                string("scaleWidth", ATTR_SCALE_WIDTH, "100%"),
                string("scaleHeight", ATTR_SCALE_HEIGHT, "100%"),
                number("scaleGravity", ATTR_SCALE_GRAVITY, Gravity.LEFT),
                number("level", ATTR_LEVEL, 5000)),
                List.of(solidShape(0xFF778899))));
        ScaleDrawable scale = inflateScale(new Resources(), null);
        assertInstanceOf(GradientDrawable.class, scale.getDrawable());

        host.putStyleAttribute(THEME_STYLE, THEME_COLOR_ATTR,
                FakeAppResourceHost.typed(TypedValue.TYPE_INT_COLOR_ARGB8,
                        0xFFAABBCC));
        host.putDocument(SCALE_ID, new XmlNode(null, "scale", List.of(
                new XmlNode.Attribute(ANDROID_NS, "drawable", ATTR_DRAWABLE,
                        TypedValue.TYPE_ATTRIBUTE, THEME_COLOR_ATTR, null),
                string("scaleWidth", ATTR_SCALE_WIDTH, "100%"),
                string("scaleHeight", ATTR_SCALE_HEIGHT, "100%")), List.of()));
        Context context = themedContext();
        ScaleDrawable colored = inflateScale(context.getResources(),
                context.getTheme());
        ColorDrawable color = assertInstanceOf(ColorDrawable.class,
                colored.getDrawable());
        assertEquals(0xFFAABBCC, color.getColor());
    }

    @Test
    void scaleDrawableGuardsNullChild() {
        ScaleDrawable empty = new ScaleDrawable(null, Gravity.CENTER, 1f, 1f);
        empty.setBounds(0, 0, 100, 100);
        empty.setLevel(5000);
        empty.draw(new Canvas());
        assertEquals(PixelFormat.TRANSPARENT, empty.getOpacity());

        host.putDocument(SCALE_ID, new XmlNode(null, "scale", List.of(
                string("scaleWidth", ATTR_SCALE_WIDTH, "50%")),
                List.of()));
        ScaleDrawable inflated = inflateScale(new Resources(), null);
        assertNull(inflated.getDrawable());
        inflated.setBounds(0, 0, 100, 100);
        inflated.setLevel(5000);
        inflated.draw(new Canvas());
        assertEquals(PixelFormat.TRANSPARENT, inflated.getOpacity());
    }

    @Test
    void clipDrawableClipsHorizontallyAndVertically() {
        ProbeDrawable child = new ProbeDrawable(PixelFormat.OPAQUE);
        ClipDrawable horizontal = new ClipDrawable(child, Gravity.LEFT,
                ClipDrawable.HORIZONTAL);
        horizontal.setBounds(0, 0, 100, 100);
        horizontal.setLevel(5000);

        assertEquals(5000, child.level);
        assertEquals(PixelFormat.TRANSLUCENT, horizontal.getOpacity());
        horizontal.draw(backendCanvas());
        assertEquals(1, child.draws);
        assertHasCall("clipRect(0.0,0.0,50.0,100.0,");

        ProbeDrawable verticalChild = new ProbeDrawable(PixelFormat.OPAQUE);
        ClipDrawable vertical = new ClipDrawable(verticalChild,
                Gravity.BOTTOM, ClipDrawable.VERTICAL);
        vertical.setBounds(0, 0, 100, 100);
        vertical.setLevel(2500);
        vertical.draw(backendCanvas());
        assertEquals(1, verticalChild.draws);
        assertHasCall("clipRect(0.0,75.0,100.0,100.0,");
        assertEquals(PixelFormat.TRANSLUCENT, vertical.getOpacity());
    }

    @Test
    void clipDrawableSkipsLevelZeroAndIsOpaqueAtFullLevel() {
        ProbeDrawable child = new ProbeDrawable(PixelFormat.OPAQUE);
        ClipDrawable clip = new ClipDrawable(child, Gravity.RIGHT,
                ClipDrawable.HORIZONTAL);
        clip.setBounds(0, 0, 100, 100);
        clip.draw(new Canvas());
        assertEquals(0, child.draws);
        assertEquals(PixelFormat.TRANSPARENT, clip.getOpacity());

        clip.setLevel(10000);
        assertEquals(PixelFormat.OPAQUE, clip.getOpacity());
        clip.draw(backendCanvas());
        assertEquals(1, child.draws);
        assertHasCall("clipRect(0.0,0.0,100.0,100.0,");
    }

    @Test
    void clipDrawableInflatesOrientationAndGravity() {
        host.putValue(SHAPE_ID, FakeAppResourceHost.text(
                "res/drawable/clip_shape.xml"));
        host.putDocument(SHAPE_ID, solidShape(0xFF0000FF));
        host.putDocument(CLIP_ID, new XmlNode(null, "clip", List.of(
                ref("drawable", ATTR_DRAWABLE, SHAPE_ID),
                number("clipOrientation", ATTR_CLIP_ORIENTATION,
                        ClipDrawable.VERTICAL),
                number("gravity", ATTR_GRAVITY, Gravity.BOTTOM)), List.of()));

        Resources resources = new Resources();
        ClipDrawable clip;
        try (XmlResourceParser parser = resources.getXml(CLIP_ID)) {
            clip = assertInstanceOf(ClipDrawable.class,
                    Drawable.createFromXml(resources, parser));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        clip.setBounds(0, 0, 100, 100);
        clip.setLevel(2500);
        clip.draw(backendCanvas());
        assertHasCall("clipRect(0.0,75.0,100.0,100.0,");
    }

    @Test
    void clipDrawableGuardsNullChild() {
        ClipDrawable clip = new ClipDrawable(null, Gravity.LEFT,
                ClipDrawable.HORIZONTAL);
        clip.setBounds(0, 0, 100, 100);
        clip.setLevel(5000);
        clip.draw(new Canvas());
        assertEquals(PixelFormat.TRANSPARENT, clip.getOpacity());
    }

    private Context themedContext() {
        Context context = new Context();
        context.getTheme().applyStyle(THEME_STYLE, true);
        return context;
    }

    private Canvas backendCanvas() {
        backend.createSurface(100, 100);
        return Canvas.tartineCreate(backend.lastSurface.getCanvas());
    }

    private void assertHasCall(String prefix) {
        assertTrue(backend.calls.stream().anyMatch(
                call -> call.startsWith(prefix)),
                "expected a " + prefix + " call in " + backend.calls);
    }

    private ScaleDrawable inflateScale(Resources resources,
            Resources.Theme theme) {
        try (XmlResourceParser parser = resources.getXml(SCALE_ID)) {
            return assertInstanceOf(ScaleDrawable.class,
                    Drawable.createFromXml(resources, parser, theme));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static XmlNode solidShape(int color) {
        return new XmlNode(null, "shape", List.of(), List.of(
                new XmlNode(null, "solid",
                        List.of(new XmlNode.Attribute(ANDROID_NS, "color",
                                ATTR_SOLID_COLOR,
                                TypedValue.TYPE_INT_COLOR_ARGB8, color, null)),
                        List.of())));
    }

    private static XmlNode.Attribute ref(String name, int id, int resId) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_REFERENCE, resId, null);
    }

    private static XmlNode.Attribute string(String name, int id,
            String value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_STRING, 0, value);
    }

    private static XmlNode.Attribute number(String name, int id, int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_INT_DEC, value, null);
    }

    /** A 50% fraction encoded the way aapt emits TYPE_FRACTION. */
    private static XmlNode.Attribute fraction(String name, int id,
            float value) {
        int mantissa = Math.round(value * 128f);
        int data = (mantissa << 8) | (1 << TypedValue.COMPLEX_RADIX_SHIFT);
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_FRACTION, data, null);
    }

    /** Records its level and draw bounds. */
    private static final class ProbeDrawable extends Drawable {
        private final int opacity;
        private int draws;
        private Rect drawnBounds;
        private int level;

        ProbeDrawable(int opacity) {
            this.opacity = opacity;
        }

        @Override
        public void draw(Canvas canvas) {
            draws++;
            drawnBounds = new Rect(getBounds());
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return opacity;
        }

        @Override
        protected boolean onLevelChange(int level) {
            this.level = level;
            return true;
        }
    }
}
