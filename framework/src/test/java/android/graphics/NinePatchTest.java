package android.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** Serialized nine-patch chunks, marker-border decoding and slice drawing. */
class NinePatchTest {

    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    private Canvas canvas(int width, int height) {
        backend.createSurface(width, height);
        return Canvas.tartineCreate(backend.lastSurface.getCanvas());
    }

    private static Bitmap solid(int width, int height, int color) {
        int[] pixels = new int[width * height];
        Arrays.fill(pixels, color);
        return Bitmap.createBitmap(pixels, width, height,
                Bitmap.Config.ARGB_8888);
    }

    @Test
    void serializedChunkSuppliesDivsAndPadding() {
        byte[] chunk = chunk(new int[] {0, 1, 3, 4}, new int[] {1, 2},
                new Rect(1, 3, 2, 4));
        NinePatch patch = new NinePatch(solid(4, 4, 0xff336699), chunk,
                "demo");

        assertEquals("demo", patch.getName());
        assertEquals(4, patch.getWidth());
        assertEquals(4, patch.getHeight());
        assertEquals(new Rect(1, 3, 2, 4), patch.tartineGetPadding());
        assertTrue(NinePatch.isNinePatchChunk(chunk));
        assertFalse(NinePatch.isNinePatchChunk(null));
        assertFalse(NinePatch.isNinePatchChunk(new byte[16]));
        assertThrows(RuntimeException.class,
                () -> new NinePatch(solid(4, 4, 0), new byte[8]));
    }

    @Test
    void markerBorderIsStrippedAndConvertedToChunkMetadata() {
        int width = 7;
        int height = 5;
        int[] pixels = new int[width * height];
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                pixels[y * width + x] = 0xff336699;
            }
        }
        // Top border: two one-pixel stretch columns (content x 0 and 4).
        pixels[1] = 0xff000000;
        pixels[5] = 0xff000000;
        // Left border: one stretch row (content y 1).
        pixels[2 * width] = 0xff000000;
        // Bottom border: content padding run x 2..4 -> left 1, right 1.
        for (int x = 2; x <= 4; x++) {
            pixels[(height - 1) * width + x] = 0xff000000;
        }
        // Right border: content padding run y 1..2 -> top 0, bottom 1.
        pixels[width + width - 1] = 0xff000000;
        pixels[2 * width + width - 1] = 0xff000000;
        Bitmap source = Bitmap.createBitmap(pixels, width, height,
                Bitmap.Config.ARGB_8888);
        source.setDensity(160);

        NinePatch patch = NinePatch.tartineFromMarkerBitmap(source, "asset");

        assertEquals(5, patch.getWidth());
        assertEquals(3, patch.getHeight());
        assertEquals(160, patch.getDensity());
        assertEquals(new Rect(1, 0, 1, 1), patch.tartineGetPadding());
        assertEquals(0xff336699, patch.getBitmap().getPixel(0, 0),
                "the marker border never reaches the drawn bitmap");
    }

    @Test
    void fixedEdgesKeepTheirSizeAndTheStretchSegmentTakesTheRest() {
        // A 3x1 bitmap whose center column stretches horizontally.
        byte[] chunk = chunk(new int[] {1, 2}, new int[] {0, 1},
                new Rect());
        NinePatch patch = new NinePatch(solid(3, 1, 0xffffffff), chunk);
        Canvas canvas = canvas(20, 20);

        patch.draw(canvas, new Rect(0, 0, 7, 1));

        List<String> images = backend.calls.stream()
                .filter(call -> call.startsWith("drawImage(")).toList();
        assertEquals(3, images.size());
        assertTrue(images.get(0).startsWith(
                "drawImage(GfxRect[0.0, 0.0, 1.0, 1.0]->"
                        + "GfxRect[0.0, 0.0, 1.0, 1.0]"));
        assertTrue(images.get(1).startsWith(
                "drawImage(GfxRect[1.0, 0.0, 2.0, 1.0]->"
                        + "GfxRect[1.0, 0.0, 6.0, 1.0]"));
        assertTrue(images.get(2).startsWith(
                "drawImage(GfxRect[2.0, 0.0, 3.0, 1.0]->"
                        + "GfxRect[6.0, 0.0, 7.0, 1.0]"));
    }

    /** Serialized Res_png_9patch, in the layout aapt2 emits in npTc. */
    private static byte[] chunk(int[] xdivs, int[] ydivs, Rect padding) {
        int xoffset = 32;
        int yoffset = xoffset + xdivs.length * 4;
        int colorsOffset = yoffset + ydivs.length * 4;
        byte[] chunk = new byte[colorsOffset];
        chunk[1] = (byte) xdivs.length;
        chunk[2] = (byte) ydivs.length;
        putLittleEndian(chunk, 4, xoffset);
        putLittleEndian(chunk, 8, yoffset);
        putBigEndian(chunk, 12, padding.left);
        putBigEndian(chunk, 16, padding.right);
        putBigEndian(chunk, 20, padding.top);
        putBigEndian(chunk, 24, padding.bottom);
        putLittleEndian(chunk, 28, colorsOffset);
        for (int i = 0; i < xdivs.length; i++) {
            putBigEndian(chunk, xoffset + i * 4, xdivs[i]);
        }
        for (int i = 0; i < ydivs.length; i++) {
            putBigEndian(chunk, yoffset + i * 4, ydivs[i]);
        }
        return chunk;
    }

    private static void putLittleEndian(byte[] data, int offset, int value) {
        for (int i = 0; i < 4; i++) {
            data[offset + i] = (byte) ((value >>> (8 * i)) & 0xFF);
        }
    }

    private static void putBigEndian(byte[] data, int offset, int value) {
        for (int i = 0; i < 4; i++) {
            data[offset + i] = (byte) ((value >>> (8 * (3 - i))) & 0xFF);
        }
    }
}
