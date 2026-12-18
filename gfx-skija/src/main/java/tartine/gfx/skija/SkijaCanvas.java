package tartine.gfx.skija;

import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Matrix33;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.PathBuilder;
import io.github.humbleui.skija.PathFillMode;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.types.IRect;
import io.github.humbleui.types.Rect;
import tartine.gfx.GfxCanvas;
import tartine.gfx.GfxClipMode;
import tartine.gfx.GfxFont;
import tartine.gfx.GfxImage;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxPath;
import tartine.gfx.GfxPicture;
import tartine.gfx.GfxRect;

/** Skija implementation of the canvas seam. */
final class SkijaCanvas implements GfxCanvas {

    private final Canvas canvas;
    private final int width;
    private final int height;
    /** Bitmap-backed target whose draw snapshot must follow pixel changes. */
    private final SkijaImage targetImage;

    SkijaCanvas(Canvas canvas, int width, int height) {
        this(canvas, width, height, null);
    }

    SkijaCanvas(Canvas canvas, int width, int height,
            SkijaImage targetImage) {
        this.canvas = canvas;
        this.width = width;
        this.height = height;
        this.targetImage = targetImage;
    }

    /** Called before a pixel-mutating operation. */
    private void changed() {
        if (targetImage != null) {
            targetImage.invalidate();
        }
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void save() {
        canvas.save();
    }

    @Override
    public void saveLayerAlpha(float left, float top, float right,
            float bottom, int alpha) {
        changed();
        canvas.saveLayerAlpha(Rect.makeLTRB(left, top, right, bottom), alpha);
    }

    @Override
    public void saveLayer(float left, float top, float right, float bottom,
            GfxPaint paint) {
        changed();
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.saveLayer(Rect.makeLTRB(left, top, right, bottom),
                    skijaPaint.paint());
        }
    }

    @Override
    public void restore() {
        canvas.restore();
    }

    @Override
    public void translate(float dx, float dy) {
        canvas.translate(dx, dy);
    }

    @Override
    public void rotate(float degrees) {
        canvas.rotate(degrees);
    }

    @Override
    public void scale(float sx, float sy) {
        canvas.scale(sx, sy);
    }

    @Override
    public void skew(float sx, float sy) {
        canvas.skew(sx, sy);
    }

    @Override
    public void concat(float[] matrix) {
        canvas.concat(new Matrix33(matrix.clone()));
    }

    @Override
    public void setMatrix(float[] matrix) {
        canvas.setMatrix(new Matrix33(matrix.clone()));
    }

    @Override
    public void getMatrix(float[] out) {
        System.arraycopy(canvas.getLocalToDeviceAsMatrix33()._mat, 0, out, 0, 9);
    }

    @Override
    public boolean clipRect(float left, float top, float right, float bottom,
            GfxClipMode mode) {
        // SkCanvas treats an inverted/empty rect as an empty clip; Skija's
        // Rect.makeLTRB rejects it, so answer the Skia semantics ourselves.
        if (isEmptyRect(left, top, right, bottom)) {
            if (mode == GfxClipMode.DIFFERENCE) {
                return hasDeviceClip();
            }
            return false;
        }
        canvas.clipRect(SkijaMappings.rect(left, top, right, bottom),
                SkijaMappings.clipMode(mode));
        return hasDeviceClip();
    }

    @Override
    public boolean clipPath(GfxPath path, GfxClipMode mode) {
        if (path.verbs.length == 0) {
            return hasDeviceClip();
        }
        try (Path skijaPath = skijaPath(path)) {
            canvas.clipPath(skijaPath, SkijaMappings.clipMode(mode));
        }
        return hasDeviceClip();
    }

    private boolean hasDeviceClip() {
        IRect bounds = canvas.getDeviceClipBounds();
        return bounds != null
                && bounds.getLeft() < bounds.getRight()
                && bounds.getTop() < bounds.getBottom();
    }

    @Override
    public GfxRect getDeviceClipBounds() {
        return SkijaMappings.rect(canvas.getDeviceClipBounds());
    }

    @Override
    public boolean quickReject(float left, float top, float right,
            float bottom) {
        if (isEmptyRect(left, top, right, bottom)) {
            return true;
        }
        return canvas.quickReject(
                SkijaMappings.rect(left, top, right, bottom));
    }

    /** Skia's empty-rect test: an inverted or zero-area rect draws nothing. */
    private static boolean isEmptyRect(float left, float top, float right,
            float bottom) {
        return !(left < right) || !(top < bottom);
    }

    @Override
    public void drawColor(int color) {
        changed();
        canvas.drawColor(color);
    }

    @Override
    public void drawRect(float left, float top, float right, float bottom,
            GfxPaint paint) {
        if (isEmptyRect(left, top, right, bottom)) {
            return;
        }
        changed();
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawRect(
                    SkijaMappings.rect(left, top, right, bottom),
                    skijaPaint.paint());
        }
    }

    @Override
    public void drawRoundRect(float left, float top, float right,
            float bottom, float rx, float ry, GfxPaint paint) {
        if (isEmptyRect(left, top, right, bottom)) {
            return;
        }
        changed();
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawRRect(
                    SkijaMappings.rrect(left, top, right, bottom, rx, ry),
                    skijaPaint.paint());
        }
    }

    @Override
    public void drawCircle(float cx, float cy, float radius, GfxPaint paint) {
        changed();
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawCircle(cx, cy, radius, skijaPaint.paint());
        }
    }

    @Override
    public void drawLine(float x0, float y0, float x1, float y1,
            GfxPaint paint) {
        changed();
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawLine(x0, y0, x1, y1, skijaPaint.paint());
        }
    }

    @Override
    public void drawPoint(float x, float y, GfxPaint paint) {
        changed();
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawPoint(x, y, skijaPaint.paint());
        }
    }

    @Override
    public void drawArc(float left, float top, float right, float bottom,
            float startAngle, float sweepAngle, boolean useCenter,
            GfxPaint paint) {
        if (isEmptyRect(left, top, right, bottom)) {
            return;
        }
        changed();
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawArc(left, top, right, bottom, startAngle, sweepAngle,
                    useCenter, skijaPaint.paint());
        }
    }

    @Override
    public void drawPath(GfxPath path, GfxPaint paint) {
        if (path.verbs.length == 0) {
            return;
        }
        changed();
        try (Path skijaPath = skijaPath(path);
                SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawPath(skijaPath, skijaPaint.paint());
        }
    }

    /** Builds a Skia path snapshot from the seam's verb/point recording. */
    private static Path skijaPath(GfxPath path) {
        try (PathBuilder builder = new PathBuilder(fillMode(path.fillMode))) {
            int at = 0;
            for (int verb : path.verbs) {
                switch (verb) {
                    case GfxPath.MOVE:
                        builder.moveTo(path.points[at], path.points[at + 1]);
                        at += 2;
                        break;
                    case GfxPath.LINE:
                        builder.lineTo(path.points[at], path.points[at + 1]);
                        at += 2;
                        break;
                    case GfxPath.QUAD:
                        builder.quadTo(path.points[at], path.points[at + 1],
                                path.points[at + 2], path.points[at + 3]);
                        at += 4;
                        break;
                    case GfxPath.CUBIC:
                        builder.cubicTo(path.points[at], path.points[at + 1],
                                path.points[at + 2], path.points[at + 3],
                                path.points[at + 4], path.points[at + 5]);
                        at += 6;
                        break;
                    case GfxPath.CLOSE:
                        builder.closePath();
                        break;
                    default:
                        throw new IllegalArgumentException(
                                "Tartine: unknown path verb " + verb);
                }
            }
            return builder.snapshot();
        }
    }

    /** Maps the seam fill rule onto Skia's path fill mode. */
    private static PathFillMode fillMode(GfxPath.FillMode mode) {
        switch (mode) {
            case EVEN_ODD:
                return PathFillMode.EVEN_ODD;
            case INVERSE_WINDING:
                return PathFillMode.INVERSE_WINDING;
            case INVERSE_EVEN_ODD:
                return PathFillMode.INVERSE_EVEN_ODD;
            default:
                return PathFillMode.WINDING;
        }
    }

    @Override
    public void drawImage(GfxImage image, GfxRect source,
            GfxRect destination, GfxPaint paint) {
        if (!(image instanceof SkijaImage)) {
            throw new IllegalArgumentException(
                    "Tartine: SkijaCanvas requires a SkijaImage");
        }
        if (isEmptyRect(source.left, source.top, source.right, source.bottom)
                || isEmptyRect(destination.left, destination.top,
                        destination.right, destination.bottom)) {
            return;
        }
        changed();
        SamplingMode sampling = paint.filterBitmap
                ? SamplingMode.LINEAR : SamplingMode.DEFAULT;
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawImageRect(((SkijaImage) image).image(),
                    SkijaMappings.rect(source.left, source.top,
                            source.right, source.bottom),
                    SkijaMappings.rect(destination.left, destination.top,
                            destination.right, destination.bottom),
                    sampling, skijaPaint.paint(), true);
        }
    }

    @Override
    public void drawText(String text, float x, float y, GfxFont font,
            GfxPaint paint) {
        if (!(font instanceof SkijaFont)) {
            throw new IllegalArgumentException(
                    "Tartine: SkijaCanvas requires a SkijaFont");
        }
        if (text.isEmpty()) {
            return;
        }
        changed();
        try (SkijaPaint skijaPaint = new SkijaPaint(paint)) {
            canvas.drawTextLine(((SkijaFont) font).textLine(text), x, y,
                    skijaPaint.paint());
        }
    }

    @Override
    public void drawPicture(GfxPicture picture) {
        if (!(picture instanceof SkijaPicture)) {
            throw new IllegalArgumentException(
                    "Tartine: SkijaCanvas requires a SkijaPicture");
        }
        changed();
        canvas.drawPicture(((SkijaPicture) picture).picture());
    }
}
