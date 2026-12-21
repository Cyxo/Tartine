package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.StateSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;

/**
 * The layer-id lookup Material's {@code MaterialCardViewHelper} relies on:
 * it swaps the checked-icon layer of the card's clickable foreground by id
 * ({@code setDrawableByLayerId}), and reads the current one back.
 */
class LayerDrawableTest {

    @Test
    void findIndexByLayerIdIsTheFirstMatchOrMinusOne() {
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                new ColorDrawable(0xFF000001),
                new ColorDrawable(0xFF000002),
                new ColorDrawable(0xFF000003),
        });
        layers.setId(0, 10);
        layers.setId(1, 20);
        layers.setId(2, 10);

        assertEquals(0, layers.findIndexByLayerId(10));
        assertEquals(1, layers.findIndexByLayerId(20));
        assertEquals(-1, layers.findIndexByLayerId(999));
    }

    @Test
    void findDrawableByLayerIdReturnsTheLayerOrNull() {
        Drawable second = new ColorDrawable(0xFF00FF00);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                new ColorDrawable(0xFFFF0000),
                second,
        });
        layers.setId(1, 7);

        assertSame(second, layers.findDrawableByLayerId(7));
        assertNull(layers.findDrawableByLayerId(8));
    }

    @Test
    void setDrawableByLayerIdReplacesTheIdentifiedLayer() {
        Drawable replacement = new ColorDrawable(0xFF123456);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                new ColorDrawable(0xFF000000),
                new ColorDrawable(0xFFFFFFFF),
        });
        layers.setId(1, 42);

        assertTrue(layers.setDrawableByLayerId(42, replacement));
        assertSame(replacement, layers.getDrawable(1));
    }

    @Test
    void individualLayerInsetsUpdateOnlyTheirEdge() {
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                new ColorDrawable(0xFF000000),
        });
        layers.setLayerInset(0, 1, 2, 3, 4);

        layers.setLayerInsetLeft(0, 5);
        layers.setLayerInsetTop(0, 6);
        layers.setLayerInsetRight(0, 7);
        layers.setLayerInsetBottom(0, 8);

        assertEquals(5, layers.getLayerInsetLeft(0));
        assertEquals(6, layers.getLayerInsetTop(0));
        assertEquals(7, layers.getLayerInsetRight(0));
        assertEquals(8, layers.getLayerInsetBottom(0));
    }

    @Test
    void setDrawableByLayerIdReportsMissingId() {
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                new ColorDrawable(0xFF000000),
        });

        assertFalse(layers.setDrawableByLayerId(1, new ColorDrawable(0)));
        assertNull(layers.findDrawableByLayerId(1));
    }

    @Test
    void inlineItemsInflateGeometryIdsAndReferencedDrawable() {
        final int shapeId = 0x7F070310;
        final int layerListId = 0x7F070311;
        final int layerId = 0x7F080001;
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putValue(shapeId, FakeAppResourceHost.text(
                "res/drawable/layer_shape.xml"));
        host.putDocument(shapeId, solidShape(0xFF102030));
        host.putDocument(layerListId, new XmlNode(null, "layer-list",
                List.of(), List.of(
                        new XmlNode(null, "item", List.of(
                                ref("id", ATTR_ID, layerId),
                                dimension("left", ATTR_LEFT, 10),
                                dimension("top", ATTR_TOP, 5),
                                dimension("right", ATTR_RIGHT, 10),
                                dimension("bottom", ATTR_BOTTOM, 5),
                                dimension("width", ATTR_WIDTH, 30),
                                dimension("height", ATTR_HEIGHT, 20),
                                number("gravity", ATTR_GRAVITY,
                                        Gravity.CENTER)),
                                List.of(solidShape(0xFFFF0000))),
                        new XmlNode(null, "item", List.of(
                                ref("drawable", ATTR_DRAWABLE, shapeId),
                                dimension("left", ATTR_LEFT, 1),
                                dimension("top", ATTR_TOP, 2),
                                dimension("right", ATTR_RIGHT, 3),
                                dimension("bottom", ATTR_BOTTOM, 4)),
                                List.of()))));
        AppResources.install(host);
        Resources resources = new Resources();
        LayerDrawable layers;
        try (XmlResourceParser parser = resources.getXml(layerListId)) {
            layers = assertInstanceOf(LayerDrawable.class,
                    Drawable.createFromXml(resources, parser));
        } catch (Exception e) {
            throw new AssertionError(e);
        }

        assertEquals(2, layers.getNumberOfLayers());
        assertEquals(layerId, layers.getId(0));
        assertEquals(30, layers.getLayerWidth(0));
        assertEquals(20, layers.getLayerHeight(0));
        assertEquals(Gravity.CENTER, layers.getLayerGravity(0));
        assertEquals(10, layers.getLayerInsetLeft(0));
        assertEquals(5, layers.getLayerInsetTop(0));
        assertEquals(10, layers.getLayerInsetRight(0));
        assertEquals(5, layers.getLayerInsetBottom(0));
        Drawable first = layers.getDrawable(0);
        Drawable second = layers.getDrawable(1);
        assertInstanceOf(GradientDrawable.class, first);
        assertInstanceOf(GradientDrawable.class, second);
        assertEquals(1, layers.getLayerInsetLeft(1));
        assertEquals(2, layers.getLayerInsetTop(1));
        assertEquals(3, layers.getLayerInsetRight(1));
        assertEquals(4, layers.getLayerInsetBottom(1));

        layers.setBounds(0, 0, 100, 100);
        assertEquals(new Rect(35, 40, 65, 60), first.getBounds());
        assertEquals(new Rect(1, 2, 97, 96), second.getBounds());
    }

    @Test
    void layersPropagateStateLevelAlphaTintHotspotAndCallbacks() {
        ProbeDrawable first = new ProbeDrawable(50, 10);
        ProbeDrawable second = new ProbeDrawable(70, 30);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {first, second});
        layers.setLayerGravity(0, Gravity.FILL);
        layers.setLayerGravity(1, Gravity.FILL);
        layers.setBounds(0, 0, 100, 100);

        assertTrue(layers.isStateful());
        assertSame(layers, first.getCallback());
        assertSame(layers, second.getCallback());
        assertEquals(new Rect(0, 0, 100, 100), first.getBounds());
        assertEquals(new Rect(0, 0, 100, 100), second.getBounds());

        layers.setState(new int[] {StateSet.STATE_PRESSED});
        assertTrue(first.pressed);
        assertTrue(second.pressed);

        layers.setLevel(2500);
        assertEquals(2500, first.level);
        assertEquals(2500, second.level);

        layers.setAlpha(123);
        assertEquals(123, first.alpha);
        assertEquals(123, second.alpha);

        ColorStateList tint = ColorStateList.valueOf(0xFF00FF00);
        layers.setTintList(tint);
        assertSame(tint, first.tintList);
        assertSame(tint, second.tintList);
        layers.setTintBlendMode(BlendMode.SCREEN);
        assertEquals(BlendMode.SCREEN, first.tintBlendMode);
        assertEquals(BlendMode.SCREEN, second.tintBlendMode);

        layers.setHotspot(12f, 34f);
        assertEquals(12f, first.hotspotX);
        assertEquals(34f, first.hotspotY);
        assertEquals(12f, second.hotspotX);
        assertEquals(34f, second.hotspotY);

        ProbeDrawable replacement = new ProbeDrawable(20, 20);
        layers.setDrawable(0, replacement);
        assertNull(first.getCallback(),
                "a replaced layer loses the LayerDrawable callback");
        assertSame(layers, replacement.getCallback());
        assertEquals(new Rect(0, 0, 100, 100), replacement.getBounds(),
                "a fresh layer without explicit gravity fills the bounds");

        ProbeDrawable extra = new ProbeDrawable(10, 10);
        assertEquals(2, layers.addLayer(extra));
        assertSame(layers, extra.getCallback());
    }

    @Test
    void paddingModesSumOrMaxChildPadding() {
        ProbeDrawable first = new ProbeDrawable(20, 30);
        first.padding.set(1, 2, 3, 4);
        first.hasPadding = true;
        ProbeDrawable second = new ProbeDrawable(40, 10);
        second.padding.set(5, 6, 7, 8);
        second.hasPadding = true;
        LayerDrawable layers = new LayerDrawable(new Drawable[] {first, second});
        layers.setLayerGravity(0, Gravity.FILL);
        layers.setLayerGravity(1, Gravity.FILL);
        layers.setBounds(0, 0, 100, 100);
        Rect padding = new Rect();

        assertEquals(LayerDrawable.PADDING_MODE_NEST, layers.getPaddingMode());
        assertTrue(layers.getPadding(padding));
        assertEquals(new Rect(6, 8, 10, 12), padding);
        assertEquals(new Rect(0, 0, 100, 100), first.getBounds());
        assertEquals(new Rect(1, 2, 97, 96), second.getBounds());
        assertEquals(44, layers.getIntrinsicWidth(),
                "nested intrinsic width includes earlier layers' padding");
        assertEquals(30, layers.getIntrinsicHeight());

        layers.setPaddingMode(LayerDrawable.PADDING_MODE_STACK);
        assertEquals(LayerDrawable.PADDING_MODE_STACK,
                layers.getPaddingMode());
        assertTrue(layers.getPadding(padding));
        assertEquals(new Rect(5, 6, 7, 8), padding);
        assertEquals(new Rect(0, 0, 100, 100), first.getBounds());
        assertEquals(new Rect(0, 0, 100, 100), second.getBounds());
        assertEquals(40, layers.getIntrinsicWidth());
        assertEquals(30, layers.getIntrinsicHeight());

        layers.setPadding(9, 8, 7, 6);
        assertTrue(layers.getPadding(padding));
        assertEquals(new Rect(9, 8, 7, 6), padding);
    }

    @Test
    void relativeInsetsMirrorWhenLayoutDirectionIsRtl() {
        ProbeDrawable child = new ProbeDrawable(20, 20);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {child});
        layers.setLayerGravity(0, Gravity.FILL);
        layers.setLayerInsetRelative(0, 10, 5, 20, 7);
        layers.setBounds(0, 0, 100, 100);
        assertEquals(new Rect(10, 5, 80, 93), child.getBounds());

        layers.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        assertEquals(View.LAYOUT_DIRECTION_RTL, child.getLayoutDirection());
        assertEquals(new Rect(20, 5, 90, 93), child.getBounds());
    }

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";
    private static final int ATTR_DRAWABLE = 0x01010199;
    private static final int ATTR_LEFT = 0x010101AD;
    private static final int ATTR_TOP = 0x010101AE;
    private static final int ATTR_RIGHT = 0x010101AF;
    private static final int ATTR_BOTTOM = 0x010101B0;
    private static final int ATTR_WIDTH = 0x01010159;
    private static final int ATTR_HEIGHT = 0x01010155;
    private static final int ATTR_GRAVITY = 0x010100AF;
    private static final int ATTR_ID = 0x010100D0;
    private static final int ATTR_SOLID_COLOR = 0x010101A5;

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

    private static XmlNode.Attribute dimension(String name, int id,
            int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_DIMENSION, value << 8, null);
    }

    private static XmlNode.Attribute number(String name, int id, int value) {
        return new XmlNode.Attribute(ANDROID_NS, name, id,
                TypedValue.TYPE_INT_DEC, value, null);
    }

    /** Records propagated drawable state and owns optional intrinsic size. */
    private static final class ProbeDrawable extends Drawable {
        private final int intrinsicWidth;
        private final int intrinsicHeight;
        private boolean pressed;
        private int level;
        private int alpha;
        private ColorStateList tintList;
        private BlendMode tintBlendMode;
        private float hotspotX;
        private float hotspotY;
        private final Rect padding = new Rect();
        private boolean hasPadding;

        ProbeDrawable(int intrinsicWidth, int intrinsicHeight) {
            this.intrinsicWidth = intrinsicWidth;
            this.intrinsicHeight = intrinsicHeight;
        }

        @Override
        public void draw(Canvas canvas) {
        }

        @Override
        public void setAlpha(int alpha) {
            this.alpha = alpha;
            super.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public int getIntrinsicWidth() {
            return intrinsicWidth;
        }

        @Override
        public int getIntrinsicHeight() {
            return intrinsicHeight;
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            pressed = false;
            for (int item : state) {
                if (item == StateSet.STATE_PRESSED) {
                    pressed = true;
                }
            }
            return true;
        }

        @Override
        protected boolean onLevelChange(int level) {
            this.level = level;
            return true;
        }

        @Override
        public void setTintList(ColorStateList tint) {
            tintList = tint;
            super.setTintList(tint);
        }

        @Override
        public void setTintBlendMode(BlendMode blendMode) {
            tintBlendMode = blendMode;
            super.setTintBlendMode(blendMode);
        }

        @Override
        public void setHotspot(float x, float y) {
            hotspotX = x;
            hotspotY = y;
        }

        @Override
        public boolean getPadding(Rect padding) {
            if (!hasPadding) {
                return false;
            }
            padding.set(this.padding);
            return true;
        }
    }
}
