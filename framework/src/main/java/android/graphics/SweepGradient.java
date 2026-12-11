package android.graphics;

/**
 * AOSP SweepGradient: the colors distributed around a center point starting
 * at the positive x axis. A sweep carries no tiling rule.
 */
public class SweepGradient extends Shader {

    private final float centerX;
    private final float centerY;
    private final int[] colors;
    private final float[] positions;

    /** AOSP multi-stop constructor; positions may be null (even spacing). */
    public SweepGradient(float centerX, float centerY, int[] colors,
            float[] positions) {
        if (colors == null || colors.length < 2) {
            throw new IllegalArgumentException("needs >= 2 number of colors");
        }
        if (positions != null && colors.length != positions.length) {
            throw new IllegalArgumentException(
                    "color and position arrays must be of equal length");
        }
        this.centerX = centerX;
        this.centerY = centerY;
        this.colors = colors.clone();
        this.positions = positions == null ? null : positions.clone();
    }

    /** AOSP two-color constructor: stops at 0 and 1. */
    public SweepGradient(float centerX, float centerY, int color0, int color1) {
        this(centerX, centerY, new int[] {color0, color1}, null);
    }

    /** AOSP two-color constructor with packed {@code @ColorLong} values. */
    public SweepGradient(float centerX, float centerY, long color0,
            long color1) {
        this(centerX, centerY, Color.toArgb(color0), Color.toArgb(color1));
    }

    /** AOSP multi-stop constructor with packed {@code @ColorLong} values. */
    public SweepGradient(float centerX, float centerY, long[] colors,
            float[] positions) {
        this(centerX, centerY, toArgb(colors), positions);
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
    public SweepGradient() {
        this(0, 0, new int[] {0, 0}, null);
    }

    float centerX() {
        return centerX;
    }

    float centerY() {
        return centerY;
    }

    int[] colors() {
        return colors.clone();
    }

    float[] positions() {
        return positions == null ? null : positions.clone();
    }
}
