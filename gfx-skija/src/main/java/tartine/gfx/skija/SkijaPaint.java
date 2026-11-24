package tartine.gfx.skija;

import io.github.humbleui.skija.BlendMode;
import io.github.humbleui.skija.ColorFilter;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import tartine.gfx.GfxBlendMode;
import tartine.gfx.GfxColorFilter;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxPaintStyle;

/**
 * Transient Skija paint built from an immutable seam snapshot. Closed after
 * each draw: Skia copies the paint state into the draw operation, so the
 * native object has no reason to outlive the call.
 */
final class SkijaPaint implements AutoCloseable {

    private final Paint paint = new Paint();
    private ColorFilter colorFilter;

    SkijaPaint(GfxPaint source) {
        paint.setColor(source.color);
        paint.setAntiAlias(source.antiAlias);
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
        if (source.colorFilter != null) {
            colorFilter = ColorFilter.makeBlend(source.colorFilter.color,
                    blendMode(source.colorFilter.mode));
            paint.setColorFilter(colorFilter);
        }
    }

    /** Maps the seam blend mode onto Skia's operator. */
    private static BlendMode blendMode(GfxBlendMode mode) {
        switch (mode) {
            case ADD:
                return BlendMode.PLUS;
            case CLEAR:
                return BlendMode.CLEAR;
            case DARKEN:
                return BlendMode.DARKEN;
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
            case LIGHTEN:
                return BlendMode.LIGHTEN;
            case MULTIPLY:
                return BlendMode.MULTIPLY;
            case OVERLAY:
                return BlendMode.OVERLAY;
            case SCREEN:
                return BlendMode.SCREEN;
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
        paint.close();
    }
}
