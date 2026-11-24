package tartine.gfx;

/**
 * Immutable snapshot of a solid-color composite filter: the seam's model of
 * {@code android.graphics.PorterDuffColorFilter}. A draw applies
 * {@code color} through {@code mode} to the source pixels (Skia's
 * {@code SkColorFilters::Blend}); {@code SRC_IN} is the common tint.
 */
public final class GfxColorFilter {

    public final int color;
    public final GfxBlendMode mode;

    /** Builds a filter; a null mode means SRC_IN. */
    public GfxColorFilter(int color, GfxBlendMode mode) {
        this.color = color;
        this.mode = mode == null ? GfxBlendMode.SRC_IN : mode;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GfxColorFilter)) {
            return false;
        }
        GfxColorFilter filter = (GfxColorFilter) other;
        return color == filter.color && mode == filter.mode;
    }

    @Override
    public int hashCode() {
        return 31 * mode.hashCode() + color;
    }

    @Override
    public String toString() {
        return "GfxColorFilter[color=0x" + Integer.toHexString(color)
                + ", mode=" + mode + "]";
    }
}
