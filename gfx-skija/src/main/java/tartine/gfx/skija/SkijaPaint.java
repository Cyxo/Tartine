package tartine.gfx.skija;

import io.github.humbleui.skija.BlendMode;
import io.github.humbleui.skija.ColorFilter;
import io.github.humbleui.skija.FilterTileMode;
import io.github.humbleui.skija.GradientStyle;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.Shader;
import tartine.gfx.GfxBlendMode;
import tartine.gfx.GfxColorFilter;
import tartine.gfx.GfxLinearGradient;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxPaintStyle;
import tartine.gfx.GfxRadialGradient;
import tartine.gfx.GfxShader;
import tartine.gfx.GfxSweepGradient;
import tartine.gfx.GfxTileMode;

/**
 * Transient Skija paint built from an immutable seam snapshot. Closed after
 * each draw: Skia copies the paint state into the draw operation, so the
 * native object has no reason to outlive the call.
 */
final class SkijaPaint implements AutoCloseable {

    private final Paint paint = new Paint();
    private ColorFilter colorFilter;
    private Shader shader;

    SkijaPaint(GfxPaint source) {
        paint.setColor(source.color);
        paint.setAntiAlias(source.antiAlias);
        paint.setBlendMode(blendMode(source.blendMode));
        switch (source.style) {
            case STROKE:
                paint.setMode(PaintMode.STROKE);
                break;
            case FILL_AND_STROKE:
                paint.setMode(PaintMode.STROKE_AND_FILL);
                break;
            default:
                paint.setMode(PaintMode.FILL);
                break;
        }
        if (source.strokeWidth > 0.0f) {
            paint.setStrokeWidth(source.strokeWidth);
        }
        switch (source.strokeCap) {
            case ROUND:
                paint.setStrokeCap(io.github.humbleui.skija.PaintStrokeCap.ROUND);
                break;
            case SQUARE:
                paint.setStrokeCap(io.github.humbleui.skija.PaintStrokeCap.SQUARE);
                break;
            default:
                paint.setStrokeCap(io.github.humbleui.skija.PaintStrokeCap.BUTT);
                break;
        }
        switch (source.strokeJoin) {
            case ROUND:
                paint.setStrokeJoin(io.github.humbleui.skija.PaintStrokeJoin.ROUND);
                break;
            case BEVEL:
                paint.setStrokeJoin(io.github.humbleui.skija.PaintStrokeJoin.BEVEL);
                break;
            default:
                paint.setStrokeJoin(io.github.humbleui.skija.PaintStrokeJoin.MITER);
                break;
        }
        if (source.colorFilter != null) {
            colorFilter = ColorFilter.makeBlend(source.colorFilter.color,
                    blendMode(source.colorFilter.mode));
            paint.setColorFilter(colorFilter);
        }
        if (source.shader != null) {
            shader = makeShader(source.shader);
            paint.setShader(shader);
        }
    }

    /** Builds the Skija shader matching a seam description. */
    private static Shader makeShader(GfxShader description) {
        if (description instanceof GfxLinearGradient) {
            GfxLinearGradient gradient = (GfxLinearGradient) description;
            return Shader.makeLinearGradient(gradient.x0, gradient.y0,
                    gradient.x1, gradient.y1, gradient.colors,
                    gradient.positions, style(gradient.tileMode));
        }
        if (description instanceof GfxRadialGradient) {
            GfxRadialGradient gradient = (GfxRadialGradient) description;
            return Shader.makeRadialGradient(gradient.centerX,
                    gradient.centerY, gradient.radius, gradient.colors,
                    gradient.positions, style(gradient.tileMode));
        }
        if (description instanceof GfxSweepGradient) {
            GfxSweepGradient gradient = (GfxSweepGradient) description;
            return Shader.makeSweepGradient(gradient.centerX,
                    gradient.centerY, gradient.colors, gradient.positions,
                    style(GfxTileMode.CLAMP));
        }
        throw new IllegalArgumentException("unknown shader: " + description);
    }

    /** Wraps a seam tile rule in the Skia gradient style. */
    private static GradientStyle style(GfxTileMode mode) {
        return new GradientStyle(tileMode(mode), true, null);
    }

    /** Maps the seam tile rule onto Skia's filter tile mode. */
    private static FilterTileMode tileMode(GfxTileMode mode) {
        switch (mode) {
            case REPEAT:
                return FilterTileMode.REPEAT;
            case MIRROR:
                return FilterTileMode.MIRROR;
            case DECAL:
                return FilterTileMode.DECAL;
            default:
                return FilterTileMode.CLAMP;
        }
    }

    /** Maps the seam blend mode onto Skia's operator. */
    private static BlendMode blendMode(GfxBlendMode mode) {
        switch (mode) {
            case ADD:
            case PLUS:
                return BlendMode.PLUS;
            case CLEAR:
                return BlendMode.CLEAR;
            case COLOR:
                return BlendMode.COLOR;
            case COLOR_BURN:
                return BlendMode.COLOR_BURN;
            case COLOR_DODGE:
                return BlendMode.COLOR_DODGE;
            case DARKEN:
                return BlendMode.DARKEN;
            case DIFFERENCE:
                return BlendMode.DIFFERENCE;
            case DST:
                return BlendMode.DST;
            case DST_ATOP:
                return BlendMode.DST_ATOP;
            case DST_IN:
                return BlendMode.DST_IN;
            case DST_OUT:
                return BlendMode.DST_OUT;
            case DST_OVER:
                return BlendMode.DST_OVER;
            case EXCLUSION:
                return BlendMode.EXCLUSION;
            case HARD_LIGHT:
                return BlendMode.HARD_LIGHT;
            case HUE:
                return BlendMode.HUE;
            case LIGHTEN:
                return BlendMode.LIGHTEN;
            case LUMINOSITY:
                return BlendMode.LUMINOSITY;
            case MODULATE:
                return BlendMode.MODULATE;
            case MULTIPLY:
                return BlendMode.MULTIPLY;
            case OVERLAY:
                return BlendMode.OVERLAY;
            case SATURATION:
                return BlendMode.SATURATION;
            case SCREEN:
                return BlendMode.SCREEN;
            case SOFT_LIGHT:
                return BlendMode.SOFT_LIGHT;
            case SRC:
                return BlendMode.SRC;
            case SRC_ATOP:
                return BlendMode.SRC_ATOP;
            case SRC_OUT:
                return BlendMode.SRC_OUT;
            case SRC_OVER:
                return BlendMode.SRC_OVER;
            case XOR:
                return BlendMode.XOR;
            default:
                return BlendMode.SRC_IN;
        }
    }

    Paint paint() {
        return paint;
    }

    @Override
    public void close() {
        if (colorFilter != null) {
            colorFilter.close();
        }
        if (shader != null) {
            shader.close();
        }
        paint.close();
    }
}
