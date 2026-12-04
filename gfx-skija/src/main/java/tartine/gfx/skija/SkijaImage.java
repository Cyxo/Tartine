package tartine.gfx.skija;

import io.github.humbleui.skija.Bitmap;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.ImageInfo;
import io.github.humbleui.skija.Pixmap;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.skija.Surface;
import java.nio.ByteBuffer;
import java.util.Objects;
import tartine.gfx.GfxImage;
import tartine.gfx.GfxSurface;

/**
 * Skija-backed raster image. A decoded image owns an immutable {@link Image};
 * a mutable raster owns a {@link Bitmap} and lazily snapshots it for drawing.
 * The snapshot is invalidated whenever the pixels change, so a bitmap drawn
 * after a canvas update always shows the current content.
 */
final class SkijaImage implements GfxImage {

    private final Image image;
    private final Bitmap bitmap;
    private Image snapshot;
    private boolean closed;

    SkijaImage(Image image) {
        this.image = Objects.requireNonNull(image, "image");
        this.bitmap = null;
    }

    SkijaImage(Bitmap bitmap) {
        this.image = null;
        this.bitmap = Objects.requireNonNull(bitmap, "bitmap");
    }

    Image image() {
        if (image != null) {
            return image;
        }
        if (snapshot == null) {
            snapshot = Image.makeFromBitmap(bitmap);
            if (snapshot == null) {
                throw new IllegalStateException(
                        "Tartine: cannot snapshot a raster bitmap");
            }
        }
        return snapshot;
    }

    /** Drops the cached draw snapshot after the bitmap pixels changed. */
    void invalidate() {
        Image stale = snapshot;
        snapshot = null;
        if (stale != null) {
            stale.close();
        }
    }

    @Override
    public int getWidth() {
        return image != null ? image.getWidth() : bitmap.getWidth();
    }

    @Override
    public int getHeight() {
        return image != null ? image.getHeight() : bitmap.getHeight();
    }

    @Override
    public int[] readPixels() {
        if (image != null) {
            Bitmap readback = new Bitmap();
            try {
                readback.allocN32Pixels(image.getWidth(), image.getHeight(),
                        false);
                if (!image.readPixels(readback, 0, 0)) {
                    throw new IllegalStateException("readPixels failed");
                }
                return readBitmapPixels(readback, 0, image.getWidth(), 0, 0,
                        image.getWidth(), image.getHeight(),
                        new int[image.getWidth() * image.getHeight()]);
            } finally {
                readback.close();
            }
        }
        return readBitmapPixels(bitmap, 0, bitmap.getWidth(), 0, 0,
                bitmap.getWidth(), bitmap.getHeight(),
                new int[bitmap.getWidth() * bitmap.getHeight()]);
    }

    @Override
    public void readPixels(int[] out, int offset, int stride,
            int x, int y, int width, int height) {
        if (image != null) {
            GfxImage.super.readPixels(out, offset, stride, x, y, width, height);
            return;
        }
        readBitmapPixels(bitmap, offset, stride, x, y, width, height, out);
    }

    @Override
    public boolean isMutable() {
        return bitmap != null;
    }

    @Override
    public void writePixels(int[] pixels, int offset, int stride,
            int x, int y, int width, int height) {
        checkMutable();
        invalidate();
        Pixmap pixmap = bitmap.peekPixels();
        if (pixmap == null) {
            throw new IllegalStateException("peekPixels failed");
        }
        try {
            ByteBuffer buffer = pixmap.getBuffer();
            int rowBytes = pixmap.getRowBytes();
            for (int row = 0; row < height; row++) {
                int source = offset + row * stride;
                int base = (y + row) * rowBytes + x * 4;
                for (int column = 0; column < width; column++) {
                    int color = pixels[source + column];
                    int alpha = color >>> 24;
                    int red = (color >> 16) & 0xFF;
                    int green = (color >> 8) & 0xFF;
                    int blue = color & 0xFF;
                    // N32 stores premultiplied BGRA bytes on little-endian.
                    if (alpha != 255) {
                        red = (red * alpha + 127) / 255;
                        green = (green * alpha + 127) / 255;
                        blue = (blue * alpha + 127) / 255;
                    }
                    int at = base + column * 4;
                    buffer.put(at, (byte) blue);
                    buffer.put(at + 1, (byte) green);
                    buffer.put(at + 2, (byte) red);
                    buffer.put(at + 3, (byte) alpha);
                }
            }
        } finally {
            pixmap.close();
        }
    }

    @Override
    public void writePixel(int x, int y, int color) {
        checkMutable();
        invalidate();
        Pixmap pixmap = bitmap.peekPixels();
        if (pixmap == null) {
            throw new IllegalStateException("peekPixels failed");
        }
        try {
            ByteBuffer buffer = pixmap.getBuffer();
            int alpha = color >>> 24;
            int red = (color >> 16) & 0xFF;
            int green = (color >> 8) & 0xFF;
            int blue = color & 0xFF;
            if (alpha != 255) {
                red = (red * alpha + 127) / 255;
                green = (green * alpha + 127) / 255;
                blue = (blue * alpha + 127) / 255;
            }
            int at = y * pixmap.getRowBytes() + x * 4;
            buffer.put(at, (byte) blue);
            buffer.put(at + 1, (byte) green);
            buffer.put(at + 2, (byte) red);
            buffer.put(at + 3, (byte) alpha);
        } finally {
            pixmap.close();
        }
    }

    @Override
    public void erase(int color) {
        checkMutable();
        invalidate();
        bitmap.erase(color);
    }

    /** Wraps this mutable raster as a drawing surface sharing its pixels. */
    GfxSurface createSurface() {
        checkMutable();
        Pixmap pixmap = bitmap.peekPixels();
        if (pixmap == null) {
            throw new IllegalStateException("peekPixels failed");
        }
        Surface surface;
        try {
            surface = Surface.wrapPixels(pixmap);
        } catch (RuntimeException | Error failure) {
            pixmap.close();
            throw failure;
        }
        return new SkijaSurface(surface, this, pixmap);
    }

    @Override
    public GfxImage resize(int width, int height, boolean filter) {
        SamplingMode sampling = filter ? SamplingMode.LINEAR
                : SamplingMode.DEFAULT;
        ImageInfo info = image().getImageInfo().withWidthHeight(width, height);
        Image scaled = image().makeScaled(info, sampling);
        if (scaled == null) {
            throw new IllegalStateException("image resize failed");
        }
        return new SkijaImage(scaled);
    }

    private void checkMutable() {
        if (closed) {
            throw new IllegalStateException("Tartine: image is closed");
        }
        if (bitmap == null) {
            throw new UnsupportedOperationException(
                    "Tartine: this image is immutable");
        }
    }

    /** Reads a region from an N32 bitmap, converting premul to straight ARGB. */
    private static int[] readBitmapPixels(Bitmap source, int offset, int stride,
            int x, int y, int width, int height, int[] out) {
        Pixmap pixmap = source.peekPixels();
        if (pixmap == null) {
            throw new IllegalStateException("peekPixels failed");
        }
        try {
            ByteBuffer buffer = pixmap.getBuffer();
            int rowBytes = pixmap.getRowBytes();
            for (int row = 0; row < height; row++) {
                int base = (y + row) * rowBytes + x * 4;
                int target = offset + row * stride;
                for (int column = 0; column < width; column++) {
                    int at = base + column * 4;
                    int blue = buffer.get(at) & 0xFF;
                    int green = buffer.get(at + 1) & 0xFF;
                    int red = buffer.get(at + 2) & 0xFF;
                    int alpha = buffer.get(at + 3) & 0xFF;
                    // N32 stores premultiplied; the seam wants straight alpha.
                    if (alpha != 0 && alpha != 255) {
                        red = Math.min(255, Math.round(red * 255f / alpha));
                        green = Math.min(255, Math.round(green * 255f / alpha));
                        blue = Math.min(255, Math.round(blue * 255f / alpha));
                    }
                    out[target + column] =
                            (alpha << 24) | (red << 16) | (green << 8) | blue;
                }
            }
            return out;
        } finally {
            pixmap.close();
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        invalidate();
        if (image != null) {
            image.close();
        } else {
            bitmap.close();
        }
    }
}
