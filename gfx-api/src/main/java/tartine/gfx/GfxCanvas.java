package tartine.gfx;

/**
 * A 2D draw target. The framework's {@code android.graphics.Canvas} delegates
 * every ported operation here.
 *
 * <p>The save/restore stack and transform are backend state; the framework
 * tracks its own save count for the AOSP-visible contract. All coordinates are
 * floats and all colors are packed ARGB ints, so no renderer type crosses the
 * seam.
 */
public interface GfxCanvas {

    /** Width of the target in pixels, or 0 when it has no device. */
    int getWidth();

    /** Height of the target in pixels, or 0 when it has no device. */
    int getHeight();

    void save();

    /** Saves a compositing layer whose restore applies {@code paint}. */
    void saveLayer(float left, float top, float right, float bottom,
            GfxPaint paint);

    /** Saves a compositing layer whose restore applies {@code alpha} (0-255). */
    void saveLayerAlpha(float left, float top, float right, float bottom,
            int alpha);

    void restore();

    void translate(float dx, float dy);

    void rotate(float degrees);

    void scale(float sx, float sy);

    void skew(float sx, float sy);

    /** Post-concatenates a row-major 3x3 matrix, Android's layout. */
    void concat(float[] matrix);

    /** Replaces the current transform with a row-major 3x3 matrix. */
    void setMatrix(float[] matrix);

    /** Copies the current row-major 3x3 transform into {@code out}. */
    void getMatrix(float[] out);

    /**
     * Applies a rectangular clip and reports whether the resulting device
     * clip is non-empty (AOSP's {@code nClipRect} answer).
     */
    boolean clipRect(float left, float top, float right, float bottom,
            GfxClipMode mode);

    /**
     * Applies a path clip and reports whether the resulting device clip is
     * non-empty.
     */
    boolean clipPath(GfxPath path, GfxClipMode mode);

    /** Current device clip bounds; never {@code null}. */
    GfxRect getDeviceClipBounds();

    /**
     * Whether the rectangle cannot intersect the current device clip
     * (Skia's conservative quick-reject test).
     */
    boolean quickReject(float left, float top, float right, float bottom);

    void drawColor(int color);

    void drawRect(float left, float top, float right, float bottom,
            GfxPaint paint);

    void drawRoundRect(float left, float top, float right, float bottom,
            float rx, float ry, GfxPaint paint);

    void drawCircle(float cx, float cy, float radius, GfxPaint paint);

    void drawLine(float x0, float y0, float x1, float y1, GfxPaint paint);

    void drawPoint(float x, float y, GfxPaint paint);

    /** Draws an arc; {@code useCenter} closes the chord through the center. */
    void drawArc(float left, float top, float right, float bottom,
            float startAngle, float sweepAngle, boolean useCenter,
            GfxPaint paint);

    /** Draws a recorded path with the paint's fill rule and style. */
    void drawPath(GfxPath path, GfxPaint paint);

    /** Draws the source rectangle of an image scaled into the destination. */
    void drawImage(GfxImage image, GfxRect source, GfxRect destination,
            GfxPaint paint);

    /** Draws {@code text} with its baseline origin at ({@code x}, {@code y}). */
    void drawText(String text, float x, float y, GfxFont font, GfxPaint paint);

    void drawPicture(GfxPicture picture);
}
