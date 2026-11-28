package tartine.gfx;

/**
 * A decoded image. Unlike a surface, this is source content: its pixels are
 * straight-alpha ARGB, ready for icon compositing and other host-side use.
 */
public interface GfxImage extends AutoCloseable {

    int getWidth();

    int getHeight();

    /** Pixels in row-major order as straight-alpha packed ARGB ints. */
    int[] readPixels();

    /**
     * Returns a new independently owned image resized to the given dimensions.
     * {@code filter} selects linear rather than nearest-neighbor sampling.
     */
    GfxImage resize(int width, int height, boolean filter);

    @Override
    void close();
}
