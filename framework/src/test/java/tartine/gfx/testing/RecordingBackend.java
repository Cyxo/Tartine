package tartine.gfx.testing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxCanvas;
import tartine.gfx.GfxClipMode;
import tartine.gfx.GfxFont;
import tartine.gfx.GfxFontMetrics;
import tartine.gfx.GfxImage;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxPath;
import tartine.gfx.GfxPicture;
import tartine.gfx.GfxPictureRecorder;
import tartine.gfx.GfxRect;
import tartine.gfx.GfxSurface;
import tartine.gfx.GfxTypeface;

/**
 * Deterministic fake backend for framework tests: no natives, fixed font
 * metrics, a readable call log, and close tracking. The clip model is a
 * single axis-aligned rectangle, which is enough for the framework's
 * INTERSECT/DIFFERENCE contract tests; a DIFFERENCE that only partially
 * covers the clip is recorded but leaves the clip unchanged (an
 * over-approximation, not a pixel-accurate Skia clip).
 */
public final class RecordingBackend implements GfxBackend {

    /** Default metrics every {@link FakeFont} reports. */
    public static final GfxFontMetrics METRICS =
            new GfxFontMetrics(-17.0f, -15.0f, 4.0f, 5.0f, 0.0f);

    /** Metrics new fonts report. Tests may replace this before creating a
     *  Paint to exercise a non-zero leading or zero metrics. */
    public GfxFontMetrics metrics = METRICS;

    /** Fixed advance per character reported by {@link FakeFont}. */
    public static final float GLYPH_WIDTH = 6.0f;

    /** Every backend call, in order. */
    public final List<String> calls = new ArrayList<>();

    /** The typeface this backend hands out (a fresh instance per lookup). */
    public FakeTypeface typeface = new FakeTypeface();

    /** Every font this backend created, in order. */
    public final List<FakeFont> fonts = new ArrayList<>();

    /** Set by decoder-failure tests; real backends answer null for bad bytes. */
    public boolean rejectImages;

    /** Dimensions returned by the next decode (and every later decode). */
    public int decodedImageWidth = 2;
    public int decodedImageHeight = 2;

    /** Most recently created objects, for assertions. */
    public FakeSurface lastSurface;
    public FakePictureRecorder lastRecorder;
    public FakeImage lastImage;
    public FakeFont lastFont;

    @Override
    public GfxSurface createSurface(int width, int height) {
        calls.add("createSurface(" + width + "x" + height + ")");
        lastSurface = new FakeSurface(width, height, calls);
        return lastSurface;
    }

    @Override
    public GfxSurface createSurface(GfxImage image) {
        calls.add("createSurface(image " + image.getWidth() + "x"
                + image.getHeight() + ")");
        lastSurface = new FakeSurface(image.getWidth(), image.getHeight(),
                calls);
        return lastSurface;
    }

    @Override
    public GfxImage createImage(int width, int height) {
        calls.add("createImage(" + width + "x" + height + ")");
        lastImage = new FakeImage(width, height, calls, true);
        return lastImage;
    }

    @Override
    public GfxPictureRecorder newPictureRecorder() {
        calls.add("newPictureRecorder");
        lastRecorder = new FakePictureRecorder(calls);
        return lastRecorder;
    }

    @Override
    public GfxTypeface defaultTypeface(String[] preferredFamilies) {
        calls.add("defaultTypeface("
                + (preferredFamilies == null ? "null"
                        : String.join(",", preferredFamilies))
                + ")");
        typeface = new FakeTypeface();
        return typeface;
    }

    @Override
    public GfxTypeface createTypeface(String familyName, int style,
            String[] fallbackFamilies) {
        calls.add("createTypeface("
                + (familyName == null ? "null" : familyName) + "," + style
                + "," + (fallbackFamilies == null ? "null"
                        : String.join(",", fallbackFamilies)) + ")");
        typeface = new FakeTypeface();
        return typeface;
    }

    @Override
    public GfxTypeface typefaceFromData(byte[] data) {
        calls.add("typefaceFromData(" + (data == null ? -1 : data.length)
                + ")");
        typeface = new FakeTypeface();
        return typeface;
    }

    @Override
    public GfxFont newFont(GfxTypeface typeface, float size, boolean subpixel) {
        calls.add("newFont(" + size + "," + subpixel + ")");
        FakeFont font = new FakeFont(size, metrics, calls);
        fonts.add(font);
        lastFont = font;
        return font;
    }

    @Override
    public GfxImage decodeImage(byte[] encoded) {
        calls.add("decodeImage(" + (encoded == null ? -1 : encoded.length) + ")");
        if (rejectImages) {
            lastImage = null;
            return null;
        }
        lastImage = new FakeImage(decodedImageWidth, decodedImageHeight, calls);
        return lastImage;
    }

    /** Clears the shared call log (keeps the backend installed). */
    public void clearCalls() {
        calls.clear();
    }

    /** Opaque typeface marker. */
    public static final class FakeTypeface implements GfxTypeface {
        @Override
        public String toString() {
            return "FakeTypeface";
        }
    }

    /** A surface whose canvas records every draw. */
    public static final class FakeSurface implements GfxSurface {
        private final int width;
        private final int height;
        private final FakeCanvas canvas;
        private final List<String> calls;
        private boolean closed;

        FakeSurface(int width, int height, List<String> calls) {
            this.width = width;
            this.height = height;
            this.calls = calls;
            this.canvas = new FakeCanvas(width, height, calls);
        }

        @Override
        public GfxCanvas getCanvas() {
            return canvas;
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
        public int[] readPixels() {
            int[] pixels = new int[width * height];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = 0xFF000000 | i;
            }
            return pixels;
        }

        @Override
        public void close() {
            closed = true;
            calls.add("surface.close");
        }

        public boolean isClosed() {
            return closed;
        }
    }

    /** Canvas that logs operations and models a rectangular clip. */
    public static final class FakeCanvas implements GfxCanvas {
        private final int width;
        private final int height;
        private final List<String> calls;
        private final List<String> ops = new ArrayList<>();
        private final ArrayDeque<GfxRect> clipStack = new ArrayDeque<>();
        private final float[] matrix = {1, 0, 0, 0, 1, 0, 0, 0, 1};
        private GfxRect clip;
        private int saveDepth;

        /** Paint supplied to the most recent image draw, for assertions. */
        public GfxPaint lastPaint;

        FakeCanvas(int width, int height, List<String> calls) {
            this.width = width;
            this.height = height;
            this.calls = calls;
            this.clip = new GfxRect(0.0f, 0.0f, width, height);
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
            clipStack.push(clip);
            saveDepth++;
            record("save");
        }

        @Override
        public void saveLayerAlpha(float left, float top, float right,
                float bottom, int alpha) {
            clipStack.push(clip);
            saveDepth++;
            record("saveLayerAlpha(" + left + "," + top + "," + right + ","
                    + bottom + "," + alpha + ")");
        }

        @Override
        public void saveLayer(float left, float top, float right, float bottom,
                GfxPaint paint) {
            clipStack.push(clip);
            saveDepth++;
            record("saveLayer(" + left + "," + top + "," + right + ","
                    + bottom + "," + paint + ")");
        }

        @Override
        public void restore() {
            if (saveDepth > 0) {
                saveDepth--;
                clip = clipStack.pop();
            }
            record("restore");
        }

        @Override
        public void translate(float dx, float dy) {
            record("translate(" + dx + "," + dy + ")");
        }

        @Override
        public void rotate(float degrees) {
            record("rotate(" + degrees + ")");
        }

        @Override
        public void scale(float sx, float sy) {
            record("scale(" + sx + "," + sy + ")");
        }

        @Override
        public void skew(float sx, float sy) {
            record("skew(" + sx + "," + sy + ")");
        }

        @Override
        public void concat(float[] matrix) {
            record("concat(" + java.util.Arrays.toString(matrix) + ")");
        }

        @Override
        public void setMatrix(float[] matrix) {
            System.arraycopy(matrix, 0, this.matrix, 0, 9);
            record("setMatrix(" + java.util.Arrays.toString(matrix) + ")");
        }

        @Override
        public void getMatrix(float[] out) {
            System.arraycopy(matrix, 0, out, 0, 9);
            record("getMatrix");
        }

        @Override
        public boolean clipRect(float left, float top, float right, float bottom,
                GfxClipMode mode) {
            GfxRect rect = new GfxRect(left, top, right, bottom);
            if (mode == GfxClipMode.INTERSECT) {
                clip = clip.intersect(rect);
            } else if (rect.contains(clip)) {
                clip = GfxRect.empty();
            }
            boolean nonEmpty = !clip.isEmpty();
            record("clipRect(" + left + "," + top + "," + right + "," + bottom
                    + "," + mode + ")=" + nonEmpty);
            return nonEmpty;
        }

        @Override
        public boolean clipPath(GfxPath path, GfxClipMode mode) {
            boolean nonEmpty = !clip.isEmpty();
            record("clipPath(verbs=" + java.util.Arrays.toString(path.verbs)
                    + "," + mode + ")=" + nonEmpty);
            return nonEmpty;
        }

        @Override
        public GfxRect getDeviceClipBounds() {
            calls.add("getDeviceClipBounds");
            return clip;
        }

        @Override
        public boolean quickReject(float left, float top, float right,
                float bottom) {
            GfxRect rect = new GfxRect(left, top, right, bottom);
            boolean rejected = clip.intersect(rect).isEmpty();
            record("quickReject(" + left + "," + top + "," + right + ","
                    + bottom + ")=" + rejected);
            return rejected;
        }

        @Override
        public void drawColor(int color) {
            record("drawColor(0x" + Integer.toHexString(color) + ")");
        }

        @Override
        public void drawRect(float left, float top, float right, float bottom,
                GfxPaint paint) {
            lastPaint = paint;
            record("drawRect(" + left + "," + top + "," + right + "," + bottom
                    + "," + paint + ")");
        }

        @Override
        public void drawRoundRect(float left, float top, float right,
                float bottom, float rx, float ry, GfxPaint paint) {
            lastPaint = paint;
            record("drawRoundRect(" + left + "," + top + "," + right + ","
                    + bottom + "," + rx + "," + ry + "," + paint + ")");
        }

        @Override
        public void drawCircle(float cx, float cy, float radius,
                GfxPaint paint) {
            record("drawCircle(" + cx + "," + cy + "," + radius + "," + paint
                    + ")");
        }

        @Override
        public void drawLine(float x0, float y0, float x1, float y1,
                GfxPaint paint) {
            record("drawLine(" + x0 + "," + y0 + "," + x1 + "," + y1 + ","
                    + paint + ")");
        }

        @Override
        public void drawPoint(float x, float y, GfxPaint paint) {
            record("drawPoint(" + x + "," + y + "," + paint + ")");
        }

        @Override
        public void drawArc(float left, float top, float right, float bottom,
                float startAngle, float sweepAngle, boolean useCenter,
                GfxPaint paint) {
            record("drawArc(" + left + "," + top + "," + right + "," + bottom
                    + "," + startAngle + "," + sweepAngle + "," + useCenter
                    + "," + paint + ")");
        }

        @Override
        public void drawImage(GfxImage image, GfxRect source,
                GfxRect destination, GfxPaint paint) {
            lastPaint = paint;
            record("drawImage(" + source + "->" + destination + "," + paint
                    + ",filter=" + paint.filterBitmap + ")");
        }

        @Override
        public void drawText(String text, float x, float y, GfxFont font,
                GfxPaint paint) {
            record("drawText(" + text + "," + x + "," + y + "," + font + ","
                    + paint + ")");
        }

        @Override
        public void drawPath(GfxPath path, GfxPaint paint) {
            lastPaint = paint;
            record("drawPath(verbs=" + java.util.Arrays.toString(path.verbs)
                    + ",points=" + java.util.Arrays.toString(path.points)
                    + ",fill=" + path.fillMode + "," + paint + ")");
        }

        @Override
        public void drawPicture(GfxPicture picture) {
            record("drawPicture(" + picture + ")");
        }

        private void record(String op) {
            calls.add(op);
            ops.add(op);
        }

        public GfxRect getClip() {
            return clip;
        }

        public int getSaveDepth() {
            return saveDepth;
        }

        /** Operations recorded on this canvas, in order. */
        public List<String> ops() {
            return List.copyOf(ops);
        }
    }

    /** Font with fixed metrics and per-character advance. */
    public static final class FakeFont implements GfxFont {
        private final float size;
        private final GfxFontMetrics metrics;
        private final List<String> calls;
        private boolean closed;

        FakeFont(float size, List<String> calls) {
            this(size, METRICS, calls);
        }

        FakeFont(float size, GfxFontMetrics metrics, List<String> calls) {
            this.size = size;
            this.metrics = metrics;
            this.calls = calls;
        }

        @Override
        public GfxFontMetrics getMetrics() {
            calls.add("font.metrics");
            return metrics;
        }

        @Override
        public float measureTextWidth(String text) {
            calls.add("font.width(" + text + ")");
            return GLYPH_WIDTH * text.length();
        }

        @Override
        public GfxRect measureText(String text) {
            calls.add("font.measure(" + text + ")");
            return new GfxRect(0.0f, metrics.ascent,
                    GLYPH_WIDTH * text.length(), metrics.descent);
        }

        @Override
        public void close() {
            closed = true;
            calls.add("font.close");
        }

        public boolean isClosed() {
            return closed;
        }

        public float getSize() {
            return size;
        }

        @Override
        public String toString() {
            return "FakeFont[size=" + size + "]";
        }
    }

    /** Immutable recorded display list. */
    public static final class FakePicture implements GfxPicture {
        private final float width;
        private final float height;
        private final List<String> ops;

        FakePicture(float width, float height, List<String> ops) {
            this.width = width;
            this.height = height;
            this.ops = List.copyOf(ops);
        }

        public List<String> ops() {
            return ops;
        }

        @Override
        public String toString() {
            return "FakePicture[" + width + "x" + height + "]";
        }
    }

    /** Recorder that seals the recorded canvas operations into a picture. */
    public static final class FakePictureRecorder implements GfxPictureRecorder {
        private final List<String> calls;
        private FakeCanvas canvas;
        private FakePicture picture;
        private boolean closed;

        FakePictureRecorder(List<String> calls) {
            this.calls = calls;
        }

        @Override
        public GfxCanvas beginRecording(float width, float height) {
            calls.add("beginRecording(" + width + "x" + height + ")");
            canvas = new FakeCanvas((int) width, (int) height, calls);
            return canvas;
        }

        @Override
        public GfxPicture finishRecordingAsPicture() {
            if (canvas == null) {
                throw new IllegalStateException("not recording");
            }
            calls.add("finishRecordingAsPicture");
            picture = new FakePicture(canvas.getWidth(), canvas.getHeight(),
                    canvas.ops());
            return picture;
        }

        @Override
        public void close() {
            closed = true;
            calls.add("recorder.close");
        }

        public FakeCanvas canvas() {
            return canvas;
        }

        public FakePicture picture() {
            return picture;
        }

        public boolean isClosed() {
            return closed;
        }
    }

    /** Decoded image with a deterministic pixel pattern. */
    public static final class FakeImage implements GfxImage {
        private final int width;
        private final int height;
        private final List<String> calls;
        private final int[] pixels;
        private final boolean mutable;
        private boolean closed;

        FakeImage(int width, int height, List<String> calls) {
            this(width, height, calls, false);
        }

        FakeImage(int width, int height, List<String> calls,
                boolean mutable) {
            this.width = width;
            this.height = height;
            this.calls = calls;
            this.mutable = mutable;
            this.pixels = new int[width * height];
            if (!mutable) {
                for (int i = 0; i < pixels.length; i++) {
                    pixels[i] = 0xFF000000 | i;
                }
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
        public int[] readPixels() {
            return pixels.clone();
        }

        @Override
        public boolean isMutable() {
            return mutable && !closed;
        }

        @Override
        public void writePixels(int[] source, int offset, int stride,
                int x, int y, int regionWidth, int regionHeight) {
            if (!isMutable()) {
                throw new UnsupportedOperationException(
                        "Tartine: this image is immutable");
            }
            calls.add("image.writePixels(" + x + "," + y + ","
                    + regionWidth + "x" + regionHeight + ")");
            for (int row = 0; row < regionHeight; row++) {
                System.arraycopy(source, offset + row * stride,
                        pixels, (y + row) * width + x, regionWidth);
            }
        }

        @Override
        public void writePixel(int x, int y, int color) {
            if (!isMutable()) {
                throw new UnsupportedOperationException(
                        "Tartine: this image is immutable");
            }
            calls.add("image.writePixel(" + x + "," + y + ")");
            pixels[y * width + x] = color;
        }

        @Override
        public void erase(int color) {
            if (!isMutable()) {
                throw new UnsupportedOperationException(
                        "Tartine: this image is immutable");
            }
            calls.add("image.erase(0x" + Integer.toHexString(color) + ")");
            java.util.Arrays.fill(pixels, color);
        }

        @Override
        public GfxImage resize(int width, int height, boolean filter) {
            calls.add("image.resize(" + width + "x" + height + ",filter="
                    + filter + ")");
            return new FakeImage(width, height, calls);
        }

        @Override
        public void close() {
            closed = true;
            calls.add("image.close");
        }

        public boolean isClosed() {
            return closed;
        }
    }
}
