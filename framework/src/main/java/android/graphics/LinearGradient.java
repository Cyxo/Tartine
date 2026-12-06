package android.graphics;

/**
 * AOSP LinearGradient: a color ramp between two points with a tiling rule
 * outside the axis. The shell keeps the description (points, stops, tile
 * mode) so the renderer can hand the identical ramp to the host engine.
 */
public class LinearGradient extends Shader {

    private final float x0;
    private final float y0;
    private final float x1;
    private final float y1;
    private final int[] colors;
    private final float[] positions;
    private final TileMode tileMode;

    /** AOSP two-color constructor: stops at 0 and 1. */
    public LinearGradient(float x0, float y0, float x1, float y1,
            int color0, int color1, TileMode tile) {
        this(x0, y0, x1, y1, new int[] {color0, color1}, null, tile);
    }

    /** AOSP multi-stop constructor; positions may be null (even spacing). */
    public LinearGradient(float x0, float y0, float x1, float y1,
            int[] colors, float[] positions, TileMode tile) {
        if (colors == null || colors.length < 2) {
            throw new IllegalArgumentException("needs >= 2 number of colors");
        }
        if (positions != null && colors.length != positions.length) {
            throw new IllegalArgumentException(
                    "color and position arrays must be of equal length");
        }
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.colors = colors.clone();
        this.positions = positions == null ? null : positions.clone();
        this.tileMode = tile == null ? TileMode.CLAMP : tile;
    }

    /** AOSP two-color constructor with packed {@code @ColorLong} values. */
    public LinearGradient(float x0, float y0, float x1, float y1,
            long color0, long color1, TileMode tile) {
        this(x0, y0, x1, y1,
                new int[] {Color.toArgb(color0), Color.toArgb(color1)},
                null, tile);
    }

    /**
     * AOSP multi-stop constructor with packed {@code @ColorLong} values
     * (Compose's brush factory uses this overload).
     */
    public LinearGradient(float x0, float y0, float x1, float y1,
            long[] colors, float[] positions, TileMode tile) {
        this(x0, y0, x1, y1, toArgb(colors), positions, tile);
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
    public LinearGradient() {
        this(0, 0, 0, 0, new int[] {0, 0}, null, TileMode.CLAMP);
    }

    float x0() {
        return x0;
    }

    float y0() {
        return y0;
    }

    float x1() {
        return x1;
    }

    float y1() {
        return y1;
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
