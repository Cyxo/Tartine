package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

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
}
