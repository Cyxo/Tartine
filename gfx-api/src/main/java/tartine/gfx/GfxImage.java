package tartine.gfx;

/**
 * A raster image: either decoded source content (icons, photos) or a mutable
 * renderer bitmap created through {@link GfxBackend#createImage(int, int)}.
 *
 * <p>Pixel arrays cross the seam as straight-alpha packed ARGB ints, matching
 * the framework's {@code Bitmap} pixel contract. A backend stores them in
 * whatever native layout its renderer prefers.
 */
public interface GfxImage extends AutoCloseable {

    int getWidth();

    int getHeight();

    /** Pixels in row-major order as straight-alpha packed ARGB ints. */
    int[] readPixels();

    /**
     * Reads a rectangular region into {@code out}. The source row {@code y+r}
     * lands at {@code offset + r * stride}; {@code stride} may be negative.
     */
    default void readPixels(int[] out, int offset, int stride,
            int x, int y, int width, int height) {
        if (out == null) {
            throw new NullPointerException("out");
        }
        int[] pixels = readPixels();
        for (int row = 0; row < height; row++) {
            System.arraycopy(pixels, (y + row) * getWidth() + x,
                    out, offset + row * stride, width);
        }
    }

    /** Whether the pixels may be replaced through the write methods. */
    default boolean isMutable() {
        return false;
    }

    /**
     * Replaces a rectangular region from straight-alpha ARGB pixels. The
     * source row {@code r} is read from {@code offset + r * stride}.
     */
    default void writePixels(int[] pixels, int offset, int stride,
            int x, int y, int width, int height) {
        throw new UnsupportedOperationException(
                "Tartine: this image is immutable");
    }

    /** Replaces one pixel with a straight-alpha ARGB color. */
    default void writePixel(int x, int y, int color) {
        writePixels(new int[] { color }, 0, 1, x, y, 1, 1);
    }

    /** Fills every pixel with a straight-alpha ARGB color. */
    default void erase(int color) {
        int width = getWidth();
        int height = getHeight();
        int[] pixels = new int[width * height];
        java.util.Arrays.fill(pixels, color);
        writePixels(pixels, 0, width, 0, 0, width, height);
    }

    /**
     * Returns a new independently owned image resized to the given dimensions.
     * {@code filter} selects linear rather than nearest-neighbor sampling.
     */
    GfxImage resize(int width, int height, boolean filter);

    @Override
    void close();
}
