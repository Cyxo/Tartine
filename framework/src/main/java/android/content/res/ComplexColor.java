package android.content.res;

/**
 * AOSP {@code ComplexColor}: the common base of a color that is more than a
 * single ARGB value, namely {@link ColorStateList} and
 * {@link GradientColor}. The shell keeps the state a drawable needs (default
 * color, statefulness, theme application) and leaves the preload caches to
 * the host.
 */
public abstract class ComplexColor {

    private int mChangingConfigurations;

    public ComplexColor() {
    }

    /** Whether the color changes with the drawable state. */
    public boolean isStateful() {
        return false;
    }

    /** Whether this complex color paints a gradient rather than a flat color. */
    public boolean isGradient() {
        return false;
    }

    /** The color used when no state or shader applies (AOSP @ColorInt). */
    public abstract int getDefaultColor();

    /** Whether a theme still has to be applied to unresolved attributes. */
    public abstract boolean canApplyTheme();

    /**
     * Returns this color or a themed copy, mirroring AOSP's
     * {@code obtainForTheme}. The shell resolves theme attributes while
     * inflating, so the default answer is the color itself.
     */
    public ComplexColor obtainForTheme(Resources.Theme theme) {
        return this;
    }

    final void setBaseChangingConfigurations(int changingConfigurations) {
        mChangingConfigurations = changingConfigurations;
    }

    public int getChangingConfigurations() {
        return mChangingConfigurations;
    }
}
