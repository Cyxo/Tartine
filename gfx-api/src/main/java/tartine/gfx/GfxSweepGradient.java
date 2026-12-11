package tartine.gfx;

import java.util.Arrays;

/**
 * Immutable sweep-gradient shader description (the seam twin of
 * {@code android.graphics.SweepGradient}): a center point and the colors
 * distributed around it. A sweep has no tiling rule of its own.
 */
public final class GfxSweepGradient implements GfxShader {

    public final float centerX;
    public final float centerY;
    public final int[] colors;
    /** Stop offsets in [0,1], or null for evenly spaced stops. */
    public final float[] positions;

    /** Builds a sweep ramp. */
    public GfxSweepGradient(float centerX, float centerY, int[] colors,
            float[] positions) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.colors = colors.clone();
        this.positions = positions == null ? null : positions.clone();
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof GfxSweepGradient)) {
            return false;
        }
        GfxSweepGradient gradient = (GfxSweepGradient) other;
        return Float.compare(centerX, gradient.centerX) == 0
                && Float.compare(centerY, gradient.centerY) == 0
                && Arrays.equals(colors, gradient.colors)
                && Arrays.equals(positions, gradient.positions);
    }

    @Override
    public int hashCode() {
        int result = Arrays.hashCode(colors);
        result = 31 * result + Arrays.hashCode(positions);
        result = 31 * result + Float.floatToIntBits(centerX);
        result = 31 * result + Float.floatToIntBits(centerY);
        return result;
    }

    @Override
    public String toString() {
        return "GfxSweepGradient[(" + centerX + "," + centerY + "), "
                + colors.length + " stops]";
    }
}
