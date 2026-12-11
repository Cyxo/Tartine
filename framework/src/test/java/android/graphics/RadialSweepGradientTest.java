package android.graphics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import tartine.gfx.GfxRadialGradient;
import tartine.gfx.GfxSweepGradient;
import tartine.gfx.GfxTileMode;

/** Radial and sweep gradient values and their mapping to the seam. */
class RadialSweepGradientTest {

    @Test
    void radialGradientMapsCenterRadiusAndStops() {
        Paint paint = new Paint();
        paint.setShader(new RadialGradient(10, 20, 30,
                new int[] {0xFF112233, 0xFF445566, 0xFF778899},
                new float[] {0f, 0.25f, 1f}, Shader.TileMode.MIRROR));

        GfxRadialGradient gradient =
                assertInstanceOf(GfxRadialGradient.class,
                        paint.tartineGfx().shader);
        assertEquals(10f, gradient.centerX);
        assertEquals(20f, gradient.centerY);
        assertEquals(30f, gradient.radius);
        assertArrayEquals(new int[] {0xFF112233, 0xFF445566, 0xFF778899},
                gradient.colors);
        assertArrayEquals(new float[] {0f, 0.25f, 1f}, gradient.positions);
        assertEquals(GfxTileMode.MIRROR, gradient.tileMode);
    }

    @Test
    void radialTwoColorLongConstructorUsesEvenStops() {
        Paint paint = new Paint();
        paint.setShader(new RadialGradient(0, 0, 5,
                Color.pack(0xFF00FF00), Color.pack(0xFF0000FF),
                Shader.TileMode.CLAMP));

        GfxRadialGradient gradient =
                (GfxRadialGradient) paint.tartineGfx().shader;
        assertArrayEquals(new int[] {0xFF00FF00, 0xFF0000FF},
                gradient.colors);
        assertNull(gradient.positions);
        assertEquals(GfxTileMode.CLAMP, gradient.tileMode);
    }

    @Test
    void radialValidatesStops() {
        assertThrows(IllegalArgumentException.class,
                () -> new RadialGradient(0, 0, 1, new int[] {1}, null,
                        Shader.TileMode.CLAMP));
        assertThrows(IllegalArgumentException.class,
                () -> new RadialGradient(0, 0, 1, new int[] {1, 2},
                        new float[] {0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
    }

    @Test
    void sweepGradientMapsCenterAndStops() {
        Paint paint = new Paint();
        paint.setShader(new SweepGradient(40, 50,
                new int[] {0xFF010203, 0xFF040506}, new float[] {0f, 1f}));

        GfxSweepGradient gradient =
                assertInstanceOf(GfxSweepGradient.class,
                        paint.tartineGfx().shader);
        assertEquals(40f, gradient.centerX);
        assertEquals(50f, gradient.centerY);
        assertArrayEquals(new int[] {0xFF010203, 0xFF040506},
                gradient.colors);
        assertArrayEquals(new float[] {0f, 1f}, gradient.positions);
    }

    @Test
    void sweepTwoColorLongConstructorUsesEvenStops() {
        Paint paint = new Paint();
        paint.setShader(new SweepGradient(1, 2,
                Color.pack(0xFFAABBCC), Color.pack(0xFFDDEEFF)));

        GfxSweepGradient gradient =
                (GfxSweepGradient) paint.tartineGfx().shader;
        assertArrayEquals(new int[] {0xFFAABBCC, 0xFFDDEEFF},
                gradient.colors);
        assertNull(gradient.positions);
    }

    @Test
    void sweepValidatesStops() {
        assertThrows(IllegalArgumentException.class,
                () -> new SweepGradient(0, 0, new int[] {1}, null));
        assertThrows(IllegalArgumentException.class,
                () -> new SweepGradient(0, 0, new int[] {1, 2},
                        new float[] {0f, 0.5f, 1f}));
    }
}
