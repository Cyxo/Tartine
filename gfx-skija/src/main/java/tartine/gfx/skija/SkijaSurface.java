package tartine.gfx.skija;

import io.github.humbleui.skija.Bitmap;
import io.github.humbleui.skija.Pixmap;
import io.github.humbleui.skija.Surface;
import java.nio.ByteBuffer;
import tartine.gfx.GfxCanvas;
import tartine.gfx.GfxSurface;

/**
 * Skija raster surface plus its canvas and ARGB readback. The native bitmap
 * used for readback is allocated once and reused, so a per-frame
 * {@link #readPixels(int[])} costs one copy into the caller's buffer.
 */
final class SkijaSurface implements GfxSurface {

    private final Surface surface;
    private final SkijaCanvas canvas;
    /** Pixel wrapper kept alive while the surface references its memory. */
    private final Pixmap pixmap;
    /** Native readback storage; allocated on the first read, reused after. */
    private Bitmap readback;
    private boolean closed;

    SkijaSurface(Surface surface) {
        this(surface, null, null);
    }

    SkijaSurface(Surface surface, SkijaImage target, Pixmap pixmap) {
        this.surface = surface;
        this.pixmap = pixmap;
        this.canvas = new SkijaCanvas(surface.getCanvas(),
                surface.getWidth(), surface.getHeight(), target);
    }

    @Override
    public GfxCanvas getCanvas() {
        return canvas;
    }

    @Override
    public int getWidth() {
        return surface.getWidth();
    }

    @Override
    public int getHeight() {
        return surface.getHeight();
    }

    @Override
    public int[] readPixels() {
        int[] out = new int[getWidth() * getHeight()];
        readPixels(out);
        return out;
    }

    @Override
    public void readPixels(int[] out) {
        int width = getWidth();
        int height = getHeight();
        if (out == null) {
            throw new NullPointerException("out");
        }
        if (out.length != width * height) {
            throw new IllegalArgumentException("readback buffer must be "
                    + (width * height) + " ints, got " + out.length);
        }
        if (readback == null) {
            readback = new Bitmap();
            readback.allocN32Pixels(width, height, false);
        }
        if (!surface.readPixels(readback, 0, 0)) {
            throw new IllegalStateException("readPixels failed");
        }
        Pixmap readbackPixels = readback.peekPixels();
        if (readbackPixels == null) {
            throw new IllegalStateException("peekPixels failed");
        }
        try {
            ByteBuffer buffer = readbackPixels.getBuffer();
            int rowBytes = readbackPixels.getRowBytes();
            for (int y = 0; y < height; y++) {
                int row = y * rowBytes;
                int target = y * width;
                for (int x = 0; x < width; x++) {
                    int base = row + x * 4;
                    int bb = buffer.get(base) & 0xFF;
                    int gg = buffer.get(base + 1) & 0xFF;
                    int rr = buffer.get(base + 2) & 0xFF;
                    int aa = buffer.get(base + 3) & 0xFF;
                    out[target + x] = (aa << 24) | (rr << 16) | (gg << 8) | bb;
                }
            }
        } finally {
            readbackPixels.close();
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        Bitmap bitmap = readback;
        readback = null;
        if (bitmap != null) {
            bitmap.close();
        }
        surface.close();
        if (pixmap != null) {
            pixmap.close();
        }
    }
}
