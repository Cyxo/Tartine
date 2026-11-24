package tartine.gfx;

/**
 * Blend/transfer mode a {@link GfxColorFilter} composites with. The names
 * mirror {@code android.graphics.PorterDuff.Mode} (and Skia's
 * {@code SkBlendMode}); a backend maps them onto its own operator set.
 */
public enum GfxBlendMode {
    ADD,
    CLEAR,
    DARKEN,
    DST,
    DST_ATOP,
    DST_IN,
    DST_OUT,
    DST_OVER,
    LIGHTEN,
    MULTIPLY,
    OVERLAY,
    SCREEN,
    SRC,
    SRC_ATOP,
    SRC_IN,
    SRC_OUT,
    SRC_OVER,
    XOR
}
