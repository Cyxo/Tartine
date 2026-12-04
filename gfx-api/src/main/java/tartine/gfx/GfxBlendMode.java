package tartine.gfx;

/**
 * Blend/transfer mode a {@link GfxPaint} composites with (and a
 * {@link GfxColorFilter} applies). The names mirror
 * {@code android.graphics.BlendMode} (and Skia's {@code SkBlendMode}); a
 * backend maps them onto its own operator set. {@link #ADD} is the legacy
 * {@code PorterDuff.Mode.ADD} spelling of {@link #PLUS}.
 */
public enum GfxBlendMode {
    ADD,
    CLEAR,
    COLOR,
    COLOR_BURN,
    COLOR_DODGE,
    DARKEN,
    DIFFERENCE,
    DST,
    DST_ATOP,
    DST_IN,
    DST_OUT,
    DST_OVER,
    EXCLUSION,
    HARD_LIGHT,
    HUE,
    LIGHTEN,
    LUMINOSITY,
    MODULATE,
    MULTIPLY,
    OVERLAY,
    PLUS,
    SATURATION,
    SCREEN,
    SOFT_LIGHT,
    SRC,
    SRC_ATOP,
    SRC_IN,
    SRC_OUT,
    SRC_OVER,
    XOR
}
