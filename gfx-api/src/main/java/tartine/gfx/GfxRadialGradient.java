package tartine.gfx;

import java.util.Arrays;

/**
 * Immutable radial-gradient shader description (the seam twin of
 * {@code android.graphics.RadialGradient}): a center point, a radius, the
 * color stops and the tiling rule outside the circle.
 */
public final class GfxRadialGradient implements GfxShader {

    public final float centerX;
    public final float centerY;
    public final float radius;
    public final int[] colors;
    /** Stop offsets in [0,1], or null for evenly spaced stops. */
    public final float[] positions;
    public final GfxTileMode tileMode;

    /** Builds a radial ramp; a null tile mode means CLAMP. */
    public GfxRadialGradient(float centerX, float centerY, float radius,
            int[] colors, float[] positions, GfxTileMode tileMode) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.radius = radius;
        this.colors = colors.clone();
        this.positions = positions == null ? null : positions.clone();
        this.tileMode = tileMode == null ? GfxTileMode.CLAMP : tileMode;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof GfxRadialGradient)) {
            return false;
        }
        GfxRadialGradient gradient = (GfxRadialGradient) other;
        return Float.compare(centerX, gradient.centerX) == 0
                && Float.compare(centerY, gradient.centerY) == 0
                && Float.compare(radius, gradient.radius) == 0
                && Arrays.equals(colors, gradient.colors)
                && Arrays.equals(positions, gradient.positions)
                && tileMode == gradient.tileMode;
    }

    @Override
    public int hashCode() {
        int result = Arrays.hashCode(colors);
        result = 31 * result + Arrays.hashCode(positions);
        result = 31 * result + Float.floatToIntBits(centerX);
        result = 31 * result + Float.floatToIntBits(centerY);
        result = 31 * result + Float.floatToIntBits(radius);
        result = 31 * result + tileMode.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "GfxRadialGradient[(" + centerX + "," + centerY + ") r="
                + radius + ", " + colors.length + " stops, " + tileMode + "]";
    }
}
