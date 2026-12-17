package android.graphics;

import android.graphics.fonts.Font;
import android.graphics.text.MeasuredText;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxCanvas;
import tartine.gfx.GfxClipMode;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxPaintStyle;
import tartine.gfx.GfxPicture;
import tartine.gfx.GfxPictureRecorder;
import tartine.gfx.GfxRect;
import tartine.gfx.GfxSurface;

    public class Canvas {

    /*
     * Renderer-seam-backed raster canvas. AOSP backs Canvas with Skia
     * natively (graphics/java/android/graphics/Canvas.java); here every
     * ported operation maps to a GfxCanvas call, and the installed backend
     * (gfx-skija at runtime) talks to Skia. The framework never imports a
     * renderer library. Ops whose port is not yet needed by a probe wall keep
     * their generated stub bodies.
     *
     * Deviations (each noted at its site):
     * - mNativeCanvasWrapper/n* natives become the GfxCanvas backing field(s).
     * - the save-count is tracked locally so rootless canvases behave like
     *   AOSP's empty raster canvas (state changes apply even with no pixels).
     * - NativeAllocationRegistry finalizer bookkeeping is dropped: the seam
     *   types own and close their native objects explicitly.
     */

    // AOSP Canvas.java:70 (mBitmap), :73 (mDrawFilter).
    // may be null
    private Bitmap mBitmap;
    // optional field set by the caller
    private DrawFilter mDrawFilter;

    // Renderer backing. null = rootless canvas (AOSP Canvas() = "empty raster
    // canvas" per :90-104, draw state still applies, pixels are nowhere).
    GfxCanvas gfx;

    // Surface bound to a bitmap target (Canvas(Bitmap)/setBitmap). Owned by
    // the canvas and closed when the target changes.
    private GfxSurface mSurface;

    // Target density, AOSP Canvas.mDensity.
    private int mDensity = Bitmap.DENSITY_NONE;

    // Recorder/recorded picture for the recording variant obtained through
    // RenderNode#beginRecording (AOSP RenderNode.java:485-526 stores the
    // RecordingCanvas and its recorder on the node side; here the recording
    // state rides on the canvas).
    GfxPictureRecorder recorder;

    // Local save-count. Tracks the same save() increments the backend would;
    // keeps semantics identical whether or not a target is attached yet
    // (deviation note at the ctor). AOSP/Skia number save levels from 1 (the
    // unsaved base state), not 0.
    int saveStack = 1;

    /**
     * Construct an empty raster canvas. Use setBitmap() to specify a bitmap to
     * draw into.  The initial target density is {@link Bitmap#DENSITY_NONE};
     * this will typically be replaced when a target bitmap is set for the
     * canvas.
     */
    public Canvas() {
        // AOSP Canvas.java:95-104: empty raster canvas via nInitRaster(0).
        // Here the renderer backing stays null until a target is bound; the
        // save-stack still tracks state (see field doc).
        gfx = null;
    }

    // Host binding: surface-backed canvas for the renderer
    // (tartine.graphics.RasterPresenter calls this; guests never see it and
    // the dex surface carries SDK signatures only).
    public static Canvas tartineCreate(GfxCanvas backing) {
        Canvas canvas = new Canvas();
        canvas.gfx = backing;
        return canvas;
    }

    public Canvas(Bitmap bitmap) {
        if (bitmap == null) {
            throw new NullPointerException("bitmap");
        }
        if (!bitmap.isMutable()) {
            throw new IllegalStateException(
                    "Immutable bitmap passed to Canvas constructor");
        }
        bindBitmap(bitmap);
    }

    /** Binds a bitmap target and creates the renderer surface over it. */
    private void bindBitmap(Bitmap bitmap) {
        mBitmap = bitmap;
        mDensity = bitmap.getDensity();
        mSurface = GfxBackend.get().createSurface(bitmap.tartineImage());
        gfx = mSurface.getCanvas();
    }

    private void releaseSurface() {
        GfxSurface surface = mSurface;
        mSurface = null;
        gfx = null;
        if (surface != null) {
            surface.close();
        }
    }

    public boolean clipOutPath(Path path) {
        return clipPath(path, Region.Op.DIFFERENCE);
    }

    public boolean clipOutRect(Rect arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->clipOutRect(Landroid/graphics/Rect;)Z");
    }

    public boolean clipOutRect(RectF arg0) {
        // AOSP Canvas.clipOutRect(RectF): subtract the rectangle from the clip.
        return clipRect(arg0.left, arg0.top, arg0.right, arg0.bottom,
                Region.Op.DIFFERENCE);
    }

    public boolean clipOutRect(float arg0, float arg1, float arg2, float arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->clipOutRect(FFFF)Z");
    }

    public boolean clipOutRect(int arg0, int arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->clipOutRect(IIII)Z");
    }

    public void clipOutShader(Shader arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->clipOutShader(Landroid/graphics/Shader;)V");
    }

    public boolean clipPath(Path path) {
        return clipPath(path, Region.Op.INTERSECT);
    }

    public boolean clipPath(Path path, Region.Op op) {
        if (path == null) {
            throw new NullPointerException("path");
        }
        if (op != Region.Op.INTERSECT && op != Region.Op.DIFFERENCE) {
            throw new IllegalArgumentException(
                    "Invalid Region.Op - only INTERSECT and DIFFERENCE are allowed");
        }
        GfxClipMode mode = op == Region.Op.DIFFERENCE
                ? GfxClipMode.DIFFERENCE : GfxClipMode.INTERSECT;
        if (gfx == null) {
            return true;
        }
        return gfx.clipPath(path.tartineGfx(), mode);
    }

    public boolean clipRect(Rect arg0) {
        // AOSP Canvas.java clipRect(Rect) intersects the current clip with the
        // bounds; SkCanvas clips intersect by default (ClipOp.INTERSECT).
        boolean clipped = clipRect((float) arg0.left, (float) arg0.top,
                (float) arg0.right, (float) arg0.bottom);
        return clipped;
    }

    public boolean clipRect(Rect arg0, Region.Op arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->clipRect(Landroid/graphics/Rect;Landroid/graphics/Region$Op;)Z");
    }

    public boolean clipRect(RectF arg0) {
        // AOSP Canvas.java: clipRect(RectF) = intersect with the current clip.
        return clipRect(arg0.left, arg0.top, arg0.right, arg0.bottom);
    }

    public boolean clipRect(RectF arg0, Region.Op arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->clipRect(Landroid/graphics/RectF;Landroid/graphics/Region$Op;)Z");
    }

    public boolean clipRect(float arg0, float arg1, float arg2, float arg3) {
        // AOSP Canvas.java: clipRect(FFFF) intersects with the current clip;
        // returns whether the canvas is non-empty after clipping (AOSP's
        // nClipRect answer). The backend's clipRect reports the non-empty
        // answer directly.
        return clipRectLtrb(arg0, arg1, arg2, arg3, GfxClipMode.INTERSECT);
    }

    /** Shared clip body for the clipRect ports (AOSP nClipRect semantics:
     *  clip with the op, then report whether the device clip is non-empty). */
    private boolean clipRectLtrb(float arg0, float arg1, float arg2, float arg3,
            GfxClipMode mode) {
        if (gfx != null) {
            return gfx.clipRect(arg0, arg1, arg2, arg3, mode);
        }
        // Rootless: AOSP's empty raster still applies the clip state for
        // later draws; the non-empty answer is conservatively true.
        return true;
    }

    public boolean clipRect(float arg0, float arg1, float arg2, float arg3, Region.Op arg4) {
        // AOSP Canvas.java:891-901 (clipRect(RectF,Op) body):
        // checkValidClipOp, then nClipRect with the op. As of P only
        // INTERSECT and DIFFERENCE reach the native leg — checkValidClipOp
        // (Canvas.java:847-854) throws for the rest, mirrored here.
        if (arg4 != Region.Op.INTERSECT
                && arg4 != Region.Op.DIFFERENCE) {
            throw new IllegalArgumentException(
                    "Invalid Region.Op - only INTERSECT and DIFFERENCE are allowed");
        }
        GfxClipMode mode = arg4 == Region.Op.DIFFERENCE
                ? GfxClipMode.DIFFERENCE
                : GfxClipMode.INTERSECT;
        return clipRectLtrb(arg0, arg1, arg2, arg3, mode);
    }

    public boolean clipRect(int arg0, int arg1, int arg2, int arg3) {
        // AOSP Canvas.java clipRect(IIII) truncates to floats and intersects.
        return clipRect((float) arg0, (float) arg1, (float) arg2, (float) arg3);
    }

    public void clipShader(Shader arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->clipShader(Landroid/graphics/Shader;)V");
    }

    public void concat(Matrix matrix) {
        if (matrix == null) {
            throw new NullPointerException("matrix");
        }
        if (gfx != null) {
            float[] values = new float[9];
            matrix.getValues(values);
            gfx.concat(values);
        }
    }

    public void concat(Matrix44 arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->concat(Landroid/graphics/Matrix44;)V");
    }

    public void disableZ() {
        // AOSP Canvas.java:243-249 + RenderNode Z-reordering hook; recording
        // variant handled in its own class. No-op without reorder support yet.
    }

    public void drawARGB(int a, int r, int g, int b) {
        // AOSP Canvas.drawARGB: pack the channels and fill.
        drawColor((a << 24) | (r << 16) | (g << 8) | b);
    }

    public void drawArc(RectF oval, float startAngle, float sweepAngle,
            boolean useCenter, Paint paint) {
        drawArc(oval.left, oval.top, oval.right, oval.bottom, startAngle,
                sweepAngle, useCenter, paint);
    }

    public void drawArc(float left, float top, float right, float bottom,
            float startAngle, float sweepAngle, boolean useCenter,
            Paint paint) {
        if (gfx != null) {
            gfx.drawArc(left, top, right, bottom, startAngle, sweepAngle,
                    useCenter, paintOf(paint));
        }
    }

    public void drawBitmap(Bitmap bitmap, Matrix matrix, Paint paint) {
        checkBitmap(bitmap);
        if (matrix == null) {
            throw new NullPointerException("matrix");
        }
        if (gfx == null) {
            return;
        }
        save();
        concat(matrix);
        drawBitmap(bitmap, 0.0f, 0.0f, paint);
        restore();
    }

    /** AOSP Canvas.drawBitmap with integer destination bounds. */
    public void drawBitmap(Bitmap bitmap, Rect source, Rect destination,
            Paint paint) {
        if (destination == null) {
            throw new NullPointerException("destination");
        }
        drawBitmap(bitmap, source,
                destination.left, destination.top,
                destination.right, destination.bottom, paint);
    }

    /** AOSP Canvas.drawBitmap: null source means the entire bitmap. */
    public void drawBitmap(Bitmap bitmap, Rect source, RectF destination,
            Paint paint) {
        if (destination == null) {
            throw new NullPointerException("destination");
        }
        drawBitmap(bitmap, source,
                destination.left, destination.top,
                destination.right, destination.bottom, paint);
    }

    /** AOSP Canvas.drawBitmap at an unscaled top-left destination. */
    public void drawBitmap(Bitmap bitmap, float left, float top, Paint paint) {
        checkBitmap(bitmap);
        drawBitmap(bitmap, null, left, top,
                left + bitmap.getWidth(), top + bitmap.getHeight(), paint);
    }

    private void drawBitmap(Bitmap bitmap, Rect source,
            float left, float top, float right, float bottom, Paint paint) {
        checkBitmap(bitmap);
        if (gfx == null) {
            return;
        }
        GfxRect src = source == null
                ? new GfxRect(0, 0, bitmap.getWidth(), bitmap.getHeight())
                : new GfxRect(source.left, source.top, source.right, source.bottom);
        gfx.drawImage(bitmap.tartineImage(), src,
                new GfxRect(left, top, right, bottom), paintOf(paint));
    }

    private static void checkBitmap(Bitmap bitmap) {
        if (bitmap == null) {
            throw new IllegalArgumentException("Cannot draw a null bitmap");
        }
        if (bitmap.isRecycled()) {
            throw new RuntimeException("Canvas: trying to use a recycled bitmap");
        }
    }

    public void drawBitmap(int[] arg0, int arg1, int arg2, float arg3, float arg4, int arg5, int arg6, boolean arg7, Paint arg8) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawBitmap([IIIFFIIZLandroid/graphics/Paint;)V");
    }

    public void drawBitmap(int[] arg0, int arg1, int arg2, int arg3, int arg4, int arg5, int arg6, boolean arg7, Paint arg8) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawBitmap([IIIIIIIZLandroid/graphics/Paint;)V");
    }

    public void drawBitmapMesh(Bitmap arg0, int arg1, int arg2, float[] arg3, int arg4, int[] arg5, int arg6, Paint arg7) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawBitmapMesh(Landroid/graphics/Bitmap;II[FI[IILandroid/graphics/Paint;)V");
    }

    public void drawCircle(float cx, float cy, float radius, Paint paint) {
        if (gfx != null) {
            gfx.drawCircle(cx, cy, radius, paintOf(paint));
        }
    }

    public void drawColor(int arg0) {
        // AOSP Canvas.java drawColor(int): SRC_OVER fill of the canvas.
        if (gfx != null) {
            gfx.drawColor(arg0);
        }
    }

    public void drawColor(int arg0, BlendMode arg1) {
        // AOSP Canvas.drawColor(int, BlendMode): fill with the mode's paint.
        drawColorWithMode(arg0, arg1);
    }

    public void drawColor(int arg0, PorterDuff.Mode arg1) {
        drawColorWithMode(arg0, arg1);
    }

    public void drawColor(long arg0) {
        // AOSP Canvas.drawColor(long): sRGB long to ARGB, then SRC_OVER.
        drawColor(Color.toArgb(arg0));
    }

    public void drawColor(long arg0, BlendMode arg1) {
        drawColor(Color.toArgb(arg0), arg1);
    }

    private void drawColorWithMode(int color, BlendMode mode) {
        if (gfx == null) {
            return;
        }
        Paint paint = new Paint();
        paint.setColor(color);
        paint.setBlendMode(mode);
        drawPaint(paint);
    }

    private void drawColorWithMode(int color, PorterDuff.Mode mode) {
        if (gfx == null) {
            return;
        }
        Paint paint = new Paint();
        paint.setColor(color);
        paint.setXfermode(new PorterDuffXfermode(mode));
        drawPaint(paint);
    }

    public void drawDoubleRoundRect(RectF arg0, float arg1, float arg2, RectF arg3, float arg4, float arg5, Paint arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawDoubleRoundRect(Landroid/graphics/RectF;FFLandroid/graphics/RectF;FFLandroid/graphics/Paint;)V");
    }

    public void drawDoubleRoundRect(RectF arg0, float[] arg1, RectF arg2, float[] arg3, Paint arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawDoubleRoundRect(Landroid/graphics/RectF;[FLandroid/graphics/RectF;[FLandroid/graphics/Paint;)V");
    }

    public void drawGlyphs(int[] arg0, int arg1, float[] arg2, int arg3, int arg4, Font arg5, Paint arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawGlyphs([II[FIILandroid/graphics/fonts/Font;Landroid/graphics/Paint;)V");
    }

    public void drawLine(float x0, float y0, float x1, float y1, Paint paint) {
        if (gfx != null) {
            gfx.drawLine(x0, y0, x1, y1, paintOf(paint));
        }
    }

    public void drawLines(float[] pts, Paint paint) {
        if (pts == null) {
            throw new NullPointerException("pts");
        }
        drawLines(pts, 0, pts.length, paint);
    }

    public void drawLines(float[] pts, int offset, int count, Paint paint) {
        if (pts == null) {
            throw new NullPointerException("pts");
        }
        if (gfx == null) {
            return;
        }
        GfxPaint snapshot = paintOf(paint);
        int end = offset + count;
        for (int at = offset; at + 3 < end && at + 3 < pts.length; at += 4) {
            gfx.drawLine(pts[at], pts[at + 1], pts[at + 2], pts[at + 3],
                    snapshot);
        }
    }

    public void drawMesh(Mesh arg0, BlendMode arg1, Paint arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawMesh(Landroid/graphics/Mesh;Landroid/graphics/BlendMode;Landroid/graphics/Paint;)V");
    }

    public void drawOval(RectF arg0, Paint arg1) {
        // AOSP Canvas.drawOval(RectF, Paint). The renderer seam exposes
        // path fills rather than an oval primitive, so build the equivalent
        // closed oval contour and replay it as a path.
        drawOval(arg0.left, arg0.top, arg0.right, arg0.bottom, arg1);
    }

    public void drawOval(float arg0, float arg1, float arg2, float arg3,
            Paint arg4) {
        // AOSP Canvas.drawOval(FFFF, Paint): native oval fill/stroke. Route
        // through Path so the same paint (fill or stroke) applies.
        if (gfx == null) {
            return;
        }
        Path oval = new Path();
        oval.addOval(arg0, arg1, arg2, arg3, Path.Direction.CW);
        drawPath(oval, arg4);
    }

    public void drawPaint(Paint paint) {
        // AOSP Canvas.drawPaint: fill the whole clip with the paint, ignoring
        // its style (the paint acts as the source shader, if it has one).
        // The seam needs a FILL snapshot, and the shader override must ride
        // along or a gradient fill would fall back to the paint's solid color
        // (a view reusing one Paint across draws would leave the old color).
        if (gfx == null) {
            return;
        }
        GfxPaint source = paintOf(paint);
        GfxPaint fill = new GfxPaint(source.color, source.antiAlias,
                GfxPaintStyle.FILL, source.strokeWidth, source.colorFilter,
                source.filterBitmap, source.blendMode, source.shader,
                source.strokeCap, source.strokeJoin);
        gfx.drawRect(0.0f, 0.0f, gfx.getWidth(), gfx.getHeight(), fill);
    }

    /** AOSP Canvas.drawPatch: integer destination bounds. */
    public void drawPatch(NinePatch patch, Rect destination, Paint paint) {
        if (patch == null || destination == null) {
            return;
        }
        patch.tartineDraw(this, new RectF(destination), paint);
    }

    /** AOSP Canvas.drawPatch: draw the nine-patch's slices into the bounds. */
    public void drawPatch(NinePatch patch, RectF destination, Paint paint) {
        if (patch == null || destination == null) {
            return;
        }
        patch.tartineDraw(this, destination, paint);
    }

    public void drawPath(Path arg0, Paint arg1) {
        // AOSP Canvas.drawPath: replay the geometry through the renderer
        // seam (fill/stroke and fill rule ride on the snapshot).
        if (gfx != null && arg0 != null) {
            gfx.drawPath(arg0.tartineGfx(), paintOf(arg1));
        }
    }

    public void drawPicture(Picture arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawPicture(Landroid/graphics/Picture;)V");
    }

    public void drawPicture(Picture arg0, Rect arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawPicture(Landroid/graphics/Picture;Landroid/graphics/Rect;)V");
    }

    public void drawPicture(Picture arg0, RectF arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawPicture(Landroid/graphics/Picture;Landroid/graphics/RectF;)V");
    }

    public void drawPoint(float x, float y, Paint paint) {
        if (gfx != null) {
            gfx.drawPoint(x, y, paintOf(paint));
        }
    }

    public void drawPoints(float[] pts, Paint paint) {
        if (pts == null) {
            throw new NullPointerException("pts");
        }
        drawPoints(pts, 0, pts.length, paint);
    }

    public void drawPoints(float[] pts, int offset, int count, Paint paint) {
        if (pts == null) {
            throw new NullPointerException("pts");
        }
        if (gfx == null) {
            return;
        }
        GfxPaint snapshot = paintOf(paint);
        int end = offset + count;
        for (int at = offset; at + 1 < end && at + 1 < pts.length; at += 2) {
            gfx.drawPoint(pts[at], pts[at + 1], snapshot);
        }
    }

    public void drawPosText(char[] arg0, int arg1, int arg2, float[] arg3, Paint arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawPosText([CII[FLandroid/graphics/Paint;)V");
    }

    public void drawPosText(String arg0, float[] arg1, Paint arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawPosText(Ljava/lang/String;[FLandroid/graphics/Paint;)V");
    }

    public void drawRGB(int r, int g, int b) {
        // AOSP Canvas.drawRGB: opaque packed channels, SRC_OVER fill.
        drawColor(0xFF000000 | (r << 16) | (g << 8) | b);
    }

    public void drawRect(Rect arg0, Paint arg1) {
        // AOSP Canvas.drawRect(Rect, Paint): left/top/right/bottom to floats.
        drawRect((float) arg0.left, (float) arg0.top,
                (float) arg0.right, (float) arg0.bottom, arg1);
    }

    public void drawRect(RectF arg0, Paint arg1) {
        drawRect(arg0.left, arg0.top, arg0.right, arg0.bottom, arg1);
    }

    public void drawRect(float arg0, float arg1, float arg2, float arg3, Paint arg4) {
        // AOSP Canvas.drawRect(FFFF, Paint) per Canvas.java drawing section;
        // direct backend drawRect equivalent.
        if (gfx != null) {
            gfx.drawRect(arg0, arg1, arg2, arg3, paintOf(arg4));
        }
    }

    public void drawRegion(Region arg0, Paint arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawRegion(Landroid/graphics/Region;Landroid/graphics/Paint;)V");
    }

    public void drawRenderNode(RenderNode arg0) {
        // AOSP RecordingCanvas.java:172-180 (drawRenderNode -> nDrawRenderNode):
        // draws the recorded display list of the node onto this canvas.
        // Rootless recording-production variant also lands here once nodes
        // supply a picture (deviation note).
        if (gfx != null && arg0 != null) {
            GfxPicture picture = arg0.tartinePicture();
            if (picture != null) {
                gfx.drawPicture(picture);
            }
        }
    }

    public void drawRoundRect(RectF arg0, float arg1, float arg2, Paint arg3) {
        // AOSP Canvas.drawRoundRect(RectF, rx, ry, Paint).
        drawRoundRect(arg0.left, arg0.top, arg0.right, arg0.bottom, arg1, arg2, arg3);
    }

    public void drawRoundRect(float arg0, float arg1, float arg2, float arg3, float arg4, float arg5, Paint arg6) {
        // AOSP Canvas.drawRoundRect(FFFFrr, Paint); direct backend RRect fill.
        if (gfx != null) {
            gfx.drawRoundRect(arg0, arg1, arg2, arg3, arg4, arg5, paintOf(arg6));
        }
    }

    public void drawText(char[] arg0, int arg1, int arg2, float arg3, float arg4, Paint arg5) {
        // AOSP Canvas.java:2176-2180 drawText(char[], int, int, float, float,
        // Paint): base nDrawText contract — glyph baseline runs at (x.y).
        // The backend draws the substring with the paint's text size on the
        // default typeface (see Paint.tartineGfxFont).
        drawTextChars(String.valueOf(arg0, arg1, arg2), arg3, arg4, arg5);
    }

    public void drawText(CharSequence arg0, int arg1, int arg2, float arg3, float arg4, Paint arg5) {
        // AOSP Canvas.java:2221 drawText(CharSequence, int, int, float, float,
        // Paint) — same base contract; [start, end) slice.
        drawTextChars(arg0.subSequence(arg1, arg2).toString(), arg3, arg4, arg5);
    }

    public void drawText(String arg0, float arg1, float arg2, Paint arg3) {
        // AOSP Canvas.java:2190-2194 drawText(String, float, float, Paint) —
        // full-string base contract.
        drawTextChars(arg0, arg1, arg2, arg3);
    }

    public void drawText(String arg0, int arg1, int arg2, float arg3, float arg4, Paint arg5) {
        // AOSP Canvas.java:2205 drawText(String, int, int, float, float,
        // Paint) — [start, end) slice of the full-string contract.
        drawTextChars(arg0.substring(arg1, arg2), arg3, arg4, arg5);
    }

    /** Shared drawText body: backend drawString at the baseline (padding
     *  none). Rootless canvases skip (no device to draw onto). The font is
     *  owned and cached by the Paint, so it is not closed here.
     *
     *  <p>AOSP's Canvas.drawText shapes the whole run, and Minikin gives
     *  {@code '\n'}/{@code '\r'} zero advance and no glyph: a device renders
     *  {@code "a\nb"} as {@code "ab"} on one baseline. Fold the controls out
     *  before handing the run to Skia, which would otherwise draw a
     *  missing-glyph box for them. Because they carry zero advance, the
     *  remaining glyphs stay in the same positions. */
    private void drawTextChars(String text, float x, float y, Paint paint) {
        if (text == null || text.isEmpty()) return;
        if (gfx == null || paint == null) return;
        String body = Paint.tartineFoldLineBreaks(text);
        if (body.isEmpty()) return;
        gfx.drawText(body, x, y, paint.tartineGfxFont(), paint.tartineGfx());
    }

    public void drawTextOnPath(char[] arg0, int arg1, int arg2, Path arg3, float arg4, float arg5, Paint arg6) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawTextOnPath([CIILandroid/graphics/Path;FFLandroid/graphics/Paint;)V");
    }

    public void drawTextOnPath(String arg0, Path arg1, float arg2, float arg3, Paint arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawTextOnPath(Ljava/lang/String;Landroid/graphics/Path;FFLandroid/graphics/Paint;)V");
    }

    public void drawTextRun(MeasuredText arg0, int arg1, int arg2, int arg3, int arg4, float arg5, float arg6, boolean arg7, Paint arg8) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawTextRun(Landroid/graphics/text/MeasuredText;IIIIFFZLandroid/graphics/Paint;)V");
    }

    public void drawTextRun(char[] text, int start, int end, int contextStart, int contextEnd, float x, float y, boolean isRtl, Paint paint) {
        if (text == null || end <= start) return;
        drawTextChars(new String(text, start, end - start), x, y, paint);
    }

    public void drawTextRun(CharSequence text, int start, int end, int contextStart, int contextEnd, float x, float y, boolean isRtl, Paint paint) {
        if (text == null || end <= start) return;
        drawTextChars(text.subSequence(start, end).toString(), x, y, paint);
    }

    public void drawVertices(Canvas.VertexMode arg0, int arg1, float[] arg2, int arg3, float[] arg4, int arg5, int[] arg6, int arg7, short[] arg8, int arg9, int arg10, Paint arg11) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->drawVertices(Landroid/graphics/Canvas$VertexMode;I[FI[FI[II[SIILandroid/graphics/Paint;)V");
    }

    public void enableZ() {
        // AOSP Canvas docs: Z reordering, no-op until RenderNode Z ordering
        // support lands; see disableZ().
    }

    public final Rect getClipBounds() {
        // AOSP Canvas.getClipBounds() allocates and fills the bound rect.
        Rect bounds = new Rect();
        if (gfx != null) {
            GfxRect clip = gfx.getDeviceClipBounds();
            if (clip == null || clip.isEmpty()) {
                return bounds;
            }
            bounds.left = (int) clip.left;
            bounds.top = (int) clip.top;
            bounds.right = (int) clip.right;
            bounds.bottom = (int) clip.bottom;
        }
        return bounds;
    }

    public boolean getClipBounds(Rect arg0) {
        // AOSP Canvas.getClipBounds(Rect): sets the receiving rect or clears it.
        if (arg0 == null) {
            throw new NullPointerException("bounds must not be null");
        }
        Rect partial = getClipBounds();
        if (partial.isEmpty() && !isClipBoundsEmpty()) {
            // AOSP marks set-empty on failure; keep parity conservatively.
            arg0.set(partial);
            return false;
        }
        arg0.set(partial);
        return !partial.isEmpty();
    }

    // Rootless canvas has no reachable clip; the bound answer is the whole
    // (implicit) viewport, which AABBs to nothing drawable. Treated as
    // non-empty to keep callers' logic identical to the attached case.
    private boolean isClipBoundsEmpty() {
        return false;
    }

    public int getDensity() {
        return mDensity;
    }

    public DrawFilter getDrawFilter() {
        // AOSP Canvas.java:73: optional DrawFilter, unset by default.
        return mDrawFilter;
    }

    public int getHeight() {
        // AOSP Canvas.getHeight returns the raster's height; rootless is 0.
        if (gfx != null) {
            return gfx.getHeight();
        }
        return 0;
    }

    public final Matrix getMatrix() {
        Matrix matrix = new Matrix();
        getMatrix(matrix);
        return matrix;
    }

    public void getMatrix(Matrix matrix) {
        if (matrix == null) {
            throw new NullPointerException("matrix");
        }
        if (gfx == null) {
            matrix.reset();
            return;
        }
        float[] values = new float[9];
        gfx.getMatrix(values);
        matrix.setValues(values);
    }

    public int getMaximumBitmapHeight() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->getMaximumBitmapHeight()I");
    }

    public int getMaximumBitmapWidth() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->getMaximumBitmapWidth()I");
    }

    public int getSaveCount() {
        // AOSP Canvas.getSaveCount(): the current save level, 1 at the base
        // state and one more per unmatched save().
        return saveStack;
    }

    public int getWidth() {
        // AOSP Canvas.getWidth returns the raster width; rootless is 0.
        if (gfx != null) {
            return gfx.getWidth();
        }
        return 0;
    }

    public boolean isHardwareAccelerated() {
        // AOSP Canvas.java:151-153: plain Canvas is never hardware accelerated;
        // RecordingCanvas overrides to true (see that class).
        return false;
    }

    public boolean isOpaque() {
        return mBitmap != null && !mBitmap.hasAlpha();
    }

    public boolean quickReject(Path arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->quickReject(Landroid/graphics/Path;)Z");
    }

    public boolean quickReject(Path arg0, Canvas.EdgeType arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->quickReject(Landroid/graphics/Path;Landroid/graphics/Canvas$EdgeType;)Z");
    }

    public boolean quickReject(RectF arg0) {
        // AOSP Canvas.quickReject(RectF) per Canvas.java.
        return quickReject(arg0.left, arg0.top, arg0.right, arg0.bottom);
    }

    public boolean quickReject(RectF arg0, Canvas.EdgeType arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->quickReject(Landroid/graphics/RectF;Landroid/graphics/Canvas$EdgeType;)Z");
    }

    public boolean quickReject(float arg0, float arg1, float arg2, float arg3) {
        // AOSP Canvas.quickReject(FFFF): backend quickReject semantics —
        // true when the rect cannot intersect the canvas' clip.
        if (gfx != null) {
            return gfx.quickReject(arg0, arg1, arg2, arg3);
        }
        return false;
    }

    public boolean quickReject(float arg0, float arg1, float arg2, float arg3, Canvas.EdgeType arg4) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/graphics/Canvas;->quickReject(FFFFLandroid/graphics/Canvas$EdgeType;)Z");
    }

    public void restore() {
        // AOSP Canvas.restore(): pop one save level off the stack. The base
        // level is never popped: extra restore() calls are no-ops.
        if (gfx != null && saveStack > 1) {
            gfx.restore();
        }
        if (saveStack > 1) {
            saveStack--;
        }
    }

    public void restoreToCount(int arg0) {
        // AOSP Canvas.restoreToCount(int): pop down to the given level.
        // Counts below the base clamp to it (the initial state).
        int target = Math.max(1, arg0);
        while (saveStack > target) {
            restore();
        }
    }

    public void rotate(float arg0) {
        // AOSP Canvas.rotate(degrees): post-multiplied rotation.
        if (gfx != null) {
            gfx.rotate(arg0);
        }
    }

    public final void rotate(float arg0, float arg1, float arg2) {
        // AOSP Canvas.rotate(degrees, px, py): translate/rotate/translate back,
        // the canonical SDK implementation delegates like this.
        translate(arg1, arg2);
        rotate(arg0);
        translate(-arg1, -arg2);
    }

    public int save() {
        // AOSP Canvas.save(): push a save level and return the *previous*
        // count (SkCanvas::save), so restoreToCount(canvas.save()) is a
        // balanced pair.
        if (gfx != null) {
            gfx.save();
        }
        return saveStack++;
    }

    public int saveLayer(RectF bounds, Paint paint) {
        return saveLayer(bounds, paint, 0);
    }

    public int saveLayer(RectF bounds, Paint paint, int saveFlags) {
        // saveFlags are deprecated and have no effect on current Android.
        if (bounds == null) {
            return saveLayerLtrb(0, 0, getWidth(), getHeight(), paint);
        }
        return saveLayerLtrb(bounds.left, bounds.top, bounds.right,
                bounds.bottom, paint);
    }

    public int saveLayer(float left, float top, float right, float bottom,
            Paint paint) {
        return saveLayerLtrb(left, top, right, bottom, paint);
    }

    public int saveLayer(float left, float top, float right, float bottom,
            Paint paint, int saveFlags) {
        return saveLayerLtrb(left, top, right, bottom, paint);
    }

    private int saveLayerLtrb(float left, float top, float right,
            float bottom, Paint paint) {
        if (gfx != null) {
            gfx.saveLayer(left, top, right, bottom, paintOf(paint));
        }
        return saveStack++;
    }

    public int saveLayerAlpha(RectF arg0, int arg1) {
        // AOSP's null bounds mean the current canvas extent.
        if (arg0 == null) {
            return saveLayerAlpha(0, 0, getWidth(), getHeight(), arg1);
        }
        return saveLayerAlpha(arg0.left, arg0.top, arg0.right, arg0.bottom,
                arg1);
    }

    public int saveLayerAlpha(RectF arg0, int arg1, int arg2) {
        // saveFlags are deprecated and have no effect on current Android.
        return saveLayerAlpha(arg0, arg1);
    }

    public int saveLayerAlpha(float arg0, float arg1, float arg2, float arg3, int arg4) {
        // Like save(), answer the previous count for restoreToCount().
        if (gfx != null) {
            gfx.saveLayerAlpha(arg0, arg1, arg2, arg3,
                    Math.max(0, Math.min(255, arg4)));
        }
        return saveStack++;
    }

    public int saveLayerAlpha(float arg0, float arg1, float arg2, float arg3, int arg4, int arg5) {
        return saveLayerAlpha(arg0, arg1, arg2, arg3, arg4);
    }

    public void scale(float arg0, float arg1) {
        // AOSP Canvas.scale(sx, sy): post-multiplied scale.
        if (gfx != null) {
            gfx.scale(arg0, arg1);
        }
    }

    public final void scale(float arg0, float arg1, float arg2, float arg3) {
        // AOSP Canvas.scale(sx, sy, px, py): scale around the pivot point.
        translate(arg2, arg3);
        scale(arg0, arg1);
        translate(-arg2, -arg3);
    }

    public void setBitmap(Bitmap bitmap) {
        if (bitmap == mBitmap) {
            return;
        }
        if (bitmap != null) {
            if (!bitmap.isMutable()) {
                throw new IllegalStateException(
                        "Immutable bitmap passed to setBitmap");
            }
            // AOSP throwIfCannotDraw: a recycled target is rejected.
            bitmap.tartineImage();
        }
        releaseSurface();
        mBitmap = null;
        if (bitmap == null) {
            mDensity = Bitmap.DENSITY_NONE;
            return;
        }
        bindBitmap(bitmap);
    }

    public void setDensity(int density) {
        mDensity = density;
    }

    public void setDrawFilter(DrawFilter arg0) {
        // AOSP Canvas.java:73-74: stores the DrawFilter (filters apply during
        // draw; none applied yet — honest gap when a filter arrives).
        mDrawFilter = arg0;
    }

    public void setMatrix(Matrix matrix) {
        if (gfx == null) {
            return;
        }
        if (matrix == null) {
            gfx.setMatrix(new float[] {1, 0, 0, 0, 1, 0, 0, 0, 1});
            return;
        }
        float[] values = new float[9];
        matrix.getValues(values);
        gfx.setMatrix(values);
    }

    public void skew(float arg0, float arg1) {
        // AOSP Canvas.skew(sx, sy): post-multiplied skew.
        if (gfx != null) {
            gfx.skew(arg0, arg1);
        }
    }

    public void translate(float arg0, float arg1) {
        // AOSP Canvas.translate(dx, dy): post-multiplied translate.
        if (gfx != null) {
            gfx.translate(arg0, arg1);
        }
    }

    /**
     * Converts a guest-press Paint to an immutable seam snapshot. Paint is
     * bridged to the module mirror before this method runs, so arg0 is a
     * real Paint here. Null paints drop to a default fill paint (AOSP ops
     * deref; null is never passed in practice).
     */
    GfxPaint paintOf(Paint paint) {
        if (paint == null) {
            return new GfxPaint(0xFF000000, false, GfxPaintStyle.FILL, 0.0f);
        }
        return paint.tartineGfx();
    }

    void tartineAttach(GfxCanvas backing) {
        // Host renderer binding seam (see tartineCreate).
        this.gfx = backing;
    }

    void tartineRecord(GfxCanvas backing, GfxPictureRecorder recorder) {
        this.gfx = backing;
        this.recorder = recorder;
    }

    public static enum EdgeType {
        AA, BW;
    }
    public static enum VertexMode {
        TRIANGLES, TRIANGLE_FAN, TRIANGLE_STRIP;
    }
}
