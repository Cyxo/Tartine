package android.graphics;

/**
 * AOSP RadialGradient: a color ramp between a center point and a circle with
 * a tiling rule outside the circle. The shell keeps the description (center,
 * radius, stops, tile mode) so the renderer can hand the identical ramp to
 * the host engine.
 */
public class RadialGradient extends Shader {

    private final float centerX;
    private final float centerY;
    private final float radius;
    private final int[] colors;
    private final float[] positions;
    private final TileMode tileMode;

    /** AOSP two-color constructor: stops at 0 and 1. */
    public RadialGradient(float centerX, float centerY, float radius,
            int centerColor, int edgeColor, TileMode tile) {
        this(centerX, centerY, radius, new int[] {centerColor, edgeColor},
                null, tile);
    }

    /** AOSP multi-stop constructor; positions may be null (even spacing). */
    public RadialGradient(float centerX, float centerY, float radius,
            int[] colors, float[] positions, TileMode tile) {
        if (colors == null || colors.length < 2) {
            throw new IllegalArgumentException("needs >= 2 number of colors");
        }
        if (positions != null && colors.length != positions.length) {
            throw new IllegalArgumentException(
                    "color and position arrays must be of equal length");
        }
        this.centerX = centerX;
        this.centerY = centerY;
        this.radius = radius;
        this.colors = colors.clone();
        this.positions = positions == null ? null : positions.clone();
        this.tileMode = tile == null ? TileMode.CLAMP : tile;
    }

    /** AOSP two-color constructor with packed {@code @ColorLong} values. */
    public RadialGradient(float centerX, float centerY, float radius,
            long centerColor, long edgeColor, TileMode tile) {
        this(centerX, centerY, radius,
                new int[] {Color.toArgb(centerColor),
                        Color.toArgb(edgeColor)},
                null, tile);
    }

    /** AOSP multi-stop constructor with packed {@code @ColorLong} values. */
    public RadialGradient(float centerX, float centerY, float radius,
            long[] colors, float[] positions, TileMode tile) {
        this(centerX, centerY, radius, toArgb(colors), positions, tile);
    }

    private static int[] toArgb(long[] colors) {
        if (colors == null) {
            throw new IllegalArgumentException("needs >= 2 number of colors");
        }
        int[] argb = new int[colors.length];
        for (int i = 0; i < colors.length; i++) {
            argb[i] = Color.toArgb(colors[i]);
        }
        return argb;
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public RadialGradient() {
        this(0, 0, 0, new int[] {0, 0}, null, TileMode.CLAMP);
    }

    float centerX() {
        return centerX;
    }

    float centerY() {
        return centerY;
    }

    float radius() {
        return radius;
    }

    int[] colors() {
        return colors.clone();
    }

    float[] positions() {
        return positions == null ? null : positions.clone();
    }

    TileMode tileMode() {
        return tileMode;
    }
}
