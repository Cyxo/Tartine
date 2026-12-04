package android.graphics;

/**
 * AOSP {@code android.graphics.BlendModeColorFilter} (API 29): a color filter
 * carrying an ARGB color and a {@link BlendMode} operator. Guests select this
 * filter over {@link PorterDuffColorFilter} when the platform supports blend
 * modes; the software seam replays it as a solid-color composite.
 */
public class BlendModeColorFilter extends ColorFilter {

    private final int mColor;
    private final BlendMode mMode;

    /** AOSP {@code BlendModeColorFilter(int, BlendMode)}. */
    public BlendModeColorFilter(int color, BlendMode mode) {
        mColor = color;
        mMode = mode;
    }

    /** The filter's ARGB color. */
    public int getColor() {
        return mColor;
    }

    /** The filter's blend operator. */
    public BlendMode getMode() {
        return mMode;
    }

    /** AOSP: two filters are equal when color and mode match. */
    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (object == null || getClass() != object.getClass()) {
            return false;
        }
        BlendModeColorFilter other = (BlendModeColorFilter) object;
        return mColor == other.mColor && mMode == other.mMode;
    }

    /** AOSP: hash joined from the mode and color. */
    @Override
    public int hashCode() {
        return 31 * mMode.hashCode() + mColor;
    }
}
