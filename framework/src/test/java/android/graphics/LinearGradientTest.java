package android.graphics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import tartine.gfx.GfxLinearGradient;
import tartine.gfx.GfxTileMode;

/** Gradient shader values and their mapping to the renderer seam. */
class LinearGradientTest {

    @Test
    void twoColorConstructorUsesEvenStops() {
        Paint paint = new Paint();
        paint.setShader(new LinearGradient(0, 0, 100, 0, 0xFF0000FF,
                0xFFFF0000, Shader.TileMode.REPEAT));

        GfxLinearGradient gradient =
                (GfxLinearGradient) paint.tartineGfx().shader;
        assertEquals(0f, gradient.x0);
        assertEquals(100f, gradient.x1);
        assertArrayEquals(new int[] {0xFF0000FF, 0xFFFF0000},
                gradient.colors);
        assertNull(gradient.positions, "evenly spaced stops");
        assertEquals(GfxTileMode.REPEAT, gradient.tileMode);
    }

    @Test
    void multiStopConstructorValidatesAndKeepsPositions() {
        Paint paint = new Paint();
        paint.setShader(new LinearGradient(0, 10, 20, 30,
                new int[] {1, 2, 3}, new float[] {0f, 0.5f, 1f},
                Shader.TileMode.MIRROR));

        GfxLinearGradient gradient =
                (GfxLinearGradient) paint.tartineGfx().shader;
        assertArrayEquals(new int[] {1, 2, 3}, gradient.colors);
        assertArrayEquals(new float[] {0f, 0.5f, 1f}, gradient.positions);
        assertEquals(GfxTileMode.MIRROR, gradient.tileMode);
        assertEquals(10f, gradient.y0);
        assertEquals(30f, gradient.y1);

        assertThrows(IllegalArgumentException.class,
                () -> new LinearGradient(0, 0, 1, 1, new int[] {1}, null,
                        Shader.TileMode.CLAMP));
        assertThrows(IllegalArgumentException.class,
                () -> new LinearGradient(0, 0, 1, 1, new int[] {1, 2},
                        new float[] {0f}, Shader.TileMode.CLAMP));
    }

    @Test
    void colorLongConstructorConvertsToArgb() {
        Paint paint = new Paint();
        paint.setShader(new LinearGradient(0, 0, 10, 0,
                new long[] {Color.pack(0xFF112233), Color.pack(0xFF445566)},
                null, Shader.TileMode.CLAMP));

        assertArrayEquals(new int[] {0xFF112233, 0xFF445566},
                ((GfxLinearGradient) paint.tartineGfx().shader).colors);
    }

    @Test
    void nonGradientShadersStaySolid() {
        Paint paint = new Paint();
        assertNull(paint.tartineGfx().shader);
        paint.setShader(new Shader());
        assertNull(paint.tartineGfx().shader);
        paint.setShader(new LinearGradient(0, 0, 1, 1, 1, 2,
                Shader.TileMode.CLAMP));
        assertNotNull(paint.tartineGfx().shader);
        paint.setShader(null);
        assertNull(paint.tartineGfx().shader);
    }
}
