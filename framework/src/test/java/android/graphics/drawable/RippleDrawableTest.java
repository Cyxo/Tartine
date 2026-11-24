package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Rect;
import org.junit.jupiter.api.Test;

/**
 * {@code RippleDrawable} is a {@link LayerDrawable} in AOSP, and Material's
 * {@code MaterialButtonHelper} stores its ripple in a field typed
 * {@code LayerDrawable}. The shell must preserve that subtype relationship;
 * a plain {@code Drawable} base fails the assignment at runtime.
 */
class RippleDrawableTest {

    @Test
    void rippleIsLayerDrawable() {
        RippleDrawable ripple = new RippleDrawable(
                ColorStateList.valueOf(0x336750A4), null, null);

        LayerDrawable layers = ripple;
        assertSame(ripple, layers);
    }

    @Test
    void contentIsLayerZeroAndMaskIsLayerOne() {
        LayerDrawable content = new LayerDrawable(new Drawable[0]);
        RippleDrawable ripple = new RippleDrawable(
                ColorStateList.valueOf(0x336750A4), content, null);

        assertEquals(content, ripple.getDrawable(0));
        assertEquals(1, ripple.getNumberOfLayers());
    }

    @Test
    void radiusAndColorRoundTrip() {
        RippleDrawable ripple = new RippleDrawable();

        ripple.setRadius(12);
        ColorStateList color = ColorStateList.valueOf(0xFF112233);
        ripple.setColor(color);

        assertEquals(12, ripple.getRadius());
        assertEquals(color, ripple.getColor());
    }

    /** A content drawable that records its own bounds when drawn. */
    private static final class BoundsProbe extends Drawable {
        private Rect drawnBounds;

        @Override
        public void draw(Canvas canvas) {
            drawnBounds = getBounds();
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    @Test
    void contentIsDrawnAtTheRippleBounds() {
        BoundsProbe content = new BoundsProbe();
        RippleDrawable ripple = new RippleDrawable(null, content, null);
        ripple.setBounds(0, 0, 40, 20);

        ripple.draw(new Canvas());

        assertEquals(new Rect(0, 0, 40, 20), content.drawnBounds);
    }
}
