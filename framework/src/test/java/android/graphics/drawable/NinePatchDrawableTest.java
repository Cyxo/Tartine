package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.NinePatch;
import android.graphics.Rect;
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** Density scaling, padding and drawing of a nine-patch drawable. */
class NinePatchDrawableTest {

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

    private static NinePatch patch(int density, Rect padding) {
        int[] pixels = new int[9];
        Arrays.fill(pixels, 0xff336699);
        Bitmap bitmap = Bitmap.createBitmap(pixels, 3, 3,
                Bitmap.Config.ARGB_8888);
        bitmap.setDensity(density);
        // Stretch only the center row/column; the edges stay fixed.
        int xoffset = 32;
        int yoffset = xoffset + 8;
        byte[] chunk = new byte[yoffset + 8];
        chunk[1] = 2;
        chunk[2] = 2;
        putLittleEndian(chunk, 4, xoffset);
        putLittleEndian(chunk, 8, yoffset);
        putBigEndian(chunk, 12, padding.left);
        putBigEndian(chunk, 16, padding.right);
        putBigEndian(chunk, 20, padding.top);
        putBigEndian(chunk, 24, padding.bottom);
        putLittleEndian(chunk, 28, chunk.length);
        putBigEndian(chunk, xoffset, 1);
        putBigEndian(chunk, xoffset + 4, 2);
        putBigEndian(chunk, yoffset, 1);
        putBigEndian(chunk, yoffset + 4, 2);
        return new NinePatch(bitmap, chunk);
    }

    @Test
    void intrinsicSizeAndPaddingScaleToTheTargetDensity() {
        NinePatchDrawable drawable = new NinePatchDrawable(null,
                patch(160, new Rect(1, 2, 3, 4)));

        assertEquals(3, drawable.getIntrinsicWidth());
        assertEquals(3, drawable.getIntrinsicHeight());

        drawable.setTargetDensity(320);

        assertEquals(6, drawable.getIntrinsicWidth());
        assertEquals(6, drawable.getIntrinsicHeight());
        Rect padding = new Rect();
        assertTrue(drawable.getPadding(padding));
        assertEquals(new Rect(2, 4, 6, 8), padding);
    }

    @Test
    void densityLessCanvasGetsTheAospDensityScale() {
        NinePatchDrawable drawable = new NinePatchDrawable(null,
                patch(160, new Rect()));
        drawable.setTargetDensity(320);
        drawable.setBounds(0, 0, 12, 12);
        Canvas canvas = canvas(40, 40);

        drawable.draw(canvas);

        assertTrue(backend.calls.contains("scale(2.0,2.0)"),
                "fixed segments scale from source to target density");
        assertTrue(backend.calls.stream().anyMatch(call -> call.startsWith(
                        "drawImage(GfxRect[0.0, 0.0, 1.0, 1.0]->"
                                + "GfxRect[0.0, 0.0, 1.0, 1.0]")),
                "the patch itself is laid out in unscaled bitmap pixels");
        assertTrue(backend.calls.contains("restore"));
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
