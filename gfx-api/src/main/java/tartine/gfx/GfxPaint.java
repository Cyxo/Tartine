package tartine.gfx;

/**
 * Immutable snapshot of the draw state the framework's
 * {@code android.graphics.Paint} carries. A draw call takes a snapshot, so a
 * backend never retains a mutable framework paint.
 */
public final class GfxPaint {

    public final int color;
    public final boolean antiAlias;
    public final GfxPaintStyle style;
    public final float strokeWidth;
    /** Solid-color composite filter ({@code Paint.getColorFilter()}), or null. */
    public final GfxColorFilter colorFilter;
    /** Whether bitmap scaling uses linear rather than nearest sampling. */
    public final boolean filterBitmap;
    /** Compositing operator; {@link GfxBlendMode#SRC_OVER} when unset. */
    public final GfxBlendMode blendMode;
    /** Shader override for the solid color, or null for solid drawing. */
    public final GfxLinearGradient shader;
    /** Stroke end shape; BUTT by default, like AOSP Paint. */
    public final GfxStrokeCap strokeCap;
    /** Stroke corner shape; MITER by default, like AOSP Paint. */
    public final GfxStrokeJoin strokeJoin;

    /** Builds a snapshot; a null style means FILL. */
    public GfxPaint(int color, boolean antiAlias, GfxPaintStyle style,
            float strokeWidth) {
        this(color, antiAlias, style, strokeWidth, null);
    }

    /** Builds a snapshot carrying a color filter; a null style means FILL. */
    public GfxPaint(int color, boolean antiAlias, GfxPaintStyle style,
            float strokeWidth, GfxColorFilter colorFilter) {
        this(color, antiAlias, style, strokeWidth, colorFilter, false);
    }

    /** Builds a snapshot with default SRC_OVER compositing. */
    public GfxPaint(int color, boolean antiAlias, GfxPaintStyle style,
            float strokeWidth, GfxColorFilter colorFilter,
            boolean filterBitmap) {
        this(color, antiAlias, style, strokeWidth, colorFilter, filterBitmap,
                null);
    }

    /**
     * Builds a complete snapshot; a null style means FILL and a null blend
     * mode means SRC_OVER.
     */
    public GfxPaint(int color, boolean antiAlias, GfxPaintStyle style,
            float strokeWidth, GfxColorFilter colorFilter,
            boolean filterBitmap, GfxBlendMode blendMode) {
        this(color, antiAlias, style, strokeWidth, colorFilter, filterBitmap,
                blendMode, null);
    }

    /** Builds a complete snapshot, optionally with a gradient shader. */
    public GfxPaint(int color, boolean antiAlias, GfxPaintStyle style,
            float strokeWidth, GfxColorFilter colorFilter,
            boolean filterBitmap, GfxBlendMode blendMode,
            GfxLinearGradient shader) {
        this(color, antiAlias, style, strokeWidth, colorFilter, filterBitmap,
                blendMode, shader, GfxStrokeCap.BUTT, GfxStrokeJoin.MITER);
    }

    /** Builds a complete snapshot including the stroke cap and join. */
    public GfxPaint(int color, boolean antiAlias, GfxPaintStyle style,
            float strokeWidth, GfxColorFilter colorFilter,
            boolean filterBitmap, GfxBlendMode blendMode,
            GfxLinearGradient shader, GfxStrokeCap strokeCap,
            GfxStrokeJoin strokeJoin) {
        this.color = color;
        this.antiAlias = antiAlias;
        this.style = style == null ? GfxPaintStyle.FILL : style;
        this.strokeWidth = strokeWidth;
        this.colorFilter = colorFilter;
        this.filterBitmap = filterBitmap;
        this.blendMode = blendMode == null
                ? GfxBlendMode.SRC_OVER : blendMode;
        this.shader = shader;
        this.strokeCap = strokeCap == null ? GfxStrokeCap.BUTT : strokeCap;
        this.strokeJoin = strokeJoin == null ? GfxStrokeJoin.MITER : strokeJoin;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GfxPaint)) {
            return false;
        }
        GfxPaint paint = (GfxPaint) other;
        return color == paint.color
                && antiAlias == paint.antiAlias
                && style == paint.style
                && Float.compare(strokeWidth, paint.strokeWidth) == 0
                && java.util.Objects.equals(colorFilter, paint.colorFilter)
                && filterBitmap == paint.filterBitmap
                && blendMode == paint.blendMode
                && java.util.Objects.equals(shader, paint.shader)
                && strokeCap == paint.strokeCap
                && strokeJoin == paint.strokeJoin;
    }

    @Override
    public int hashCode() {
        int result = color;
        result = 31 * result + (antiAlias ? 1 : 0);
        result = 31 * result + style.hashCode();
        result = 31 * result + Float.floatToIntBits(strokeWidth);
        result = 31 * result + java.util.Objects.hashCode(colorFilter);
        result = 31 * result + (filterBitmap ? 1 : 0);
        result = 31 * result + blendMode.hashCode();
        result = 31 * result + java.util.Objects.hashCode(shader);
        result = 31 * result + strokeCap.hashCode();
        result = 31 * result + strokeJoin.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "GfxPaint[color=0x" + Integer.toHexString(color)
                + ", antiAlias=" + antiAlias + ", style=" + style
                + ", strokeWidth=" + strokeWidth
                + ", colorFilter=" + colorFilter
                + ", blendMode=" + blendMode + "]";
    }
}
