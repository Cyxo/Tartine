package tartine.gfx;

import java.util.Arrays;

/**
 * Immutable linear-gradient shader description (the seam twin of
 * {@code android.graphics.LinearGradient}): two end points, the color stops
 * and the tiling rule outside the gradient axis.
 */
public final class GfxLinearGradient implements GfxShader {

    public final float x0;
    public final float y0;
    public final float x1;
    public final float y1;
    public final int[] colors;
    /** Stop offsets in [0,1], or null for evenly spaced stops. */
    public final float[] positions;
    public final GfxTileMode tileMode;

    /** Builds a ramp; a null tile mode means CLAMP, positions may be null. */
    public GfxLinearGradient(float x0, float y0, float x1, float y1,
            int[] colors, float[] positions, GfxTileMode tileMode) {
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.colors = colors.clone();
        this.positions = positions == null ? null : positions.clone();
        this.tileMode = tileMode == null ? GfxTileMode.CLAMP : tileMode;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof GfxLinearGradient)) {
            return false;
        }
        GfxLinearGradient gradient = (GfxLinearGradient) other;
        return Float.compare(x0, gradient.x0) == 0
                && Float.compare(y0, gradient.y0) == 0
                && Float.compare(x1, gradient.x1) == 0
                && Float.compare(y1, gradient.y1) == 0
                && Arrays.equals(colors, gradient.colors)
                && Arrays.equals(positions, gradient.positions)
                && tileMode == gradient.tileMode;
    }

    @Override
    public int hashCode() {
        int result = Arrays.hashCode(colors);
        result = 31 * result + Arrays.hashCode(positions);
        result = 31 * result + Float.floatToIntBits(x0);
        result = 31 * result + Float.floatToIntBits(y0);
        result = 31 * result + Float.floatToIntBits(x1);
        result = 31 * result + Float.floatToIntBits(y1);
        result = 31 * result + tileMode.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "GfxLinearGradient[(" + x0 + "," + y0 + ") -> (" + x1 + ","
                + y1 + "), " + colors.length + " stops, " + tileMode + "]";
    }
}
