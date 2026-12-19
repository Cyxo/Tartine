package android.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * AOSP {@code NinePatch}: a bitmap plus the chunk that describes which rows
 * and columns may stretch when the bitmap is drawn into a larger rectangle.
 *
 * <p>The shell keeps the chunk in its serialized {@code Res_png_9patch} form
 * (the layout aapt2 writes into a compiled PNG's {@code npTc} chunk): a
 * four-byte header, little-endian div-array offsets, big-endian padding and
 * big-endian div arrays. Each pair of divs delimits one <em>stretchable</em>
 * segment; the segments outside and between pairs stay fixed. That is the
 * same contract {@code NinePatchUtils.SetLatticeDivs} hands to Skia's
 * lattice iterator on a device.
 */
public class NinePatch {

    private static final int HEADER_SIZE = 32;
    private static final int NOT_DESERIALIZED = 0;

    private final Bitmap mBitmap;
    private final String mSrcName;
    private final int[] mXDivs;
    private final int[] mYDivs;
    private final Rect mPadding;
    private Paint mPaint;

    public NinePatch(Bitmap bitmap, byte[] chunk) {
        this(bitmap, chunk, null);
    }

    public NinePatch(Bitmap bitmap, byte[] chunk, String srcName) {
        if (bitmap == null) {
            throw new NullPointerException("bitmap");
        }
        if (chunk == null) {
            throw new NullPointerException("chunk");
        }
        if (chunk.length < HEADER_SIZE) {
            throw new RuntimeException("Array too small for chunk.");
        }
        if (chunk[0] == -1) {
            throw new RuntimeException("Invalid nine-patch chunk.");
        }
        mBitmap = bitmap;
        mSrcName = srcName;
        int numXDivs = chunk[1] & 0xFF;
        int numYDivs = chunk[2] & 0xFF;
        int xOffset = readIntLittleEndian(chunk, 4);
        int yOffset = readIntLittleEndian(chunk, 8);
        // A chunk that was already deserialized carries its arrays right
        // after the header instead of at the serialized offsets.
        if (!rangeValid(chunk, xOffset, numXDivs)) {
            xOffset = HEADER_SIZE;
        }
        if (!rangeValid(chunk, yOffset, numYDivs)) {
            yOffset = xOffset + numXDivs * 4;
        }
        mPadding = new Rect(readIntBigEndian(chunk, 12),
                readIntBigEndian(chunk, 20), readIntBigEndian(chunk, 16),
                readIntBigEndian(chunk, 24));
        mXDivs = readDivs(chunk, xOffset, numXDivs, bitmap.getWidth());
        mYDivs = readDivs(chunk, yOffset, numYDivs, bitmap.getHeight());
    }

    private static boolean rangeValid(byte[] chunk, int offset, int count) {
        return offset >= HEADER_SIZE && count >= 0
                && offset + (long) count * 4 <= chunk.length;
    }

    private static int[] readDivs(byte[] chunk, int offset, int count,
            int size) {
        int pairs = count / 2;
        int[] divs = new int[pairs * 2];
        for (int i = 0; i < divs.length; i++) {
            int value = readIntBigEndian(chunk, offset + i * 4);
            divs[i] = Math.max(0, Math.min(size, value));
        }
        return divs;
    }

    /**
     * Tartine: builds a nine-patch from an <em>uncompiled</em> {@code .9.png}
     * bitmap. SDK {@code data/res} assets and the committed framework bitmap
     * baseline still carry the one-pixel marker border and no {@code npTc}
     * chunk; aapt2 strips that border and derives the chunk at build time, so
     * the runtime does the same derivation here. Black pixels on the top and
     * left border mark the stretchable segments, black runs on the bottom and
     * right border mark the content padding, and the border itself is removed
     * from the bitmap so no marker ever reaches the raster.
     */
    public static NinePatch tartineFromMarkerBitmap(Bitmap source, String name) {
        if (source == null) {
            throw new NullPointerException("source");
        }
        int width = source.getWidth();
        int height = source.getHeight();
        if (width < 3 || height < 3) {
            throw new IllegalArgumentException(
                    "nine-patch source must include its 1px marker border");
        }
        int contentWidth = width - 2;
        int contentHeight = height - 2;
        int[] xDivs = borderDivs(source, true, width, contentWidth);
        int[] yDivs = borderDivs(source, false, height, contentHeight);
        int[] horizontal = markerExtents(source, true, width);
        int[] vertical = markerExtents(source, false, height);
        Rect padding = new Rect(
                horizontal[0] < 0 ? 0 : horizontal[0] - 1,
                vertical[0] < 0 ? 0 : vertical[0] - 1,
                horizontal[0] < 0 ? 0 : contentWidth - horizontal[1],
                vertical[0] < 0 ? 0 : contentHeight - vertical[1]);
        // Copy the content pixels directly instead of drawing a sub-bitmap:
        // the marker border disappears without depending on a renderer.
        int[] content = new int[contentWidth * contentHeight];
        source.getPixels(content, 0, contentWidth, 1, 1,
                contentWidth, contentHeight);
        Bitmap bitmap = Bitmap.createBitmap(content, contentWidth,
                contentHeight, Bitmap.Config.ARGB_8888);
        bitmap.setDensity(source.getDensity());
        return new NinePatch(bitmap, serializeChunk(xDivs, yDivs, padding),
                name);
    }

    /** Tartine: the content padding encoded in this patch's chunk. */
    public Rect tartineGetPadding() {
        return new Rect(mPadding);
    }

    private static int[] borderDivs(Bitmap source, boolean horizontal,
            int size, int contentSize) {
        List<Integer> divs = new ArrayList<>();
        int start = -1;
        for (int i = 1; i <= size - 2; i++) {
            int pixel = horizontal ? source.getPixel(i, 0)
                    : source.getPixel(0, i);
            boolean marker = isMarker(pixel);
            if (marker && start < 0) {
                start = i;
            }
            if (!marker && start >= 0) {
                divs.add(start - 1);
                divs.add(i - 1);
                start = -1;
            }
        }
        if (start >= 0) {
            divs.add(start - 1);
            divs.add(size - 2);
        }
        if (divs.isEmpty()) {
            // No stretch marker: the whole axis stretches, as aapt2 emits.
            return new int[] {0, contentSize};
        }
        int[] result = new int[divs.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = divs.get(i);
        }
        return result;
    }

    private static int[] markerExtents(Bitmap source, boolean bottomBorder,
            int size) {
        int first = -1;
        int last = -1;
        for (int i = 1; i <= size - 2; i++) {
            int pixel = bottomBorder
                    ? source.getPixel(i, source.getHeight() - 1)
                    : source.getPixel(source.getWidth() - 1, i);
            if (isMarker(pixel)) {
                if (first < 0) {
                    first = i;
                }
                last = i;
            }
        }
        return new int[] {first, last};
    }

    private static boolean isMarker(int pixel) {
        return (pixel & 0xFF000000) == 0xFF000000
                && (pixel & 0x00FFFFFF) == 0;
    }

    private static byte[] serializeChunk(int[] xDivs, int[] yDivs,
            Rect padding) {
        int xOffset = HEADER_SIZE;
        int yOffset = xOffset + xDivs.length * 4;
        int colorsOffset = yOffset + yDivs.length * 4;
        byte[] chunk = new byte[colorsOffset];
        chunk[0] = NOT_DESERIALIZED;
        chunk[1] = (byte) xDivs.length;
        chunk[2] = (byte) yDivs.length;
        chunk[3] = 0;
        writeIntLittleEndian(chunk, 4, xOffset);
        writeIntLittleEndian(chunk, 8, yOffset);
        writeIntBigEndian(chunk, 12, padding.left);
        writeIntBigEndian(chunk, 16, padding.right);
        writeIntBigEndian(chunk, 20, padding.top);
        writeIntBigEndian(chunk, 24, padding.bottom);
        writeIntLittleEndian(chunk, 28, colorsOffset);
        for (int i = 0; i < xDivs.length; i++) {
            writeIntBigEndian(chunk, xOffset + i * 4, xDivs[i]);
        }
        for (int i = 0; i < yDivs.length; i++) {
            writeIntBigEndian(chunk, yOffset + i * 4, yDivs[i]);
        }
        return chunk;
    }

    private static int readIntLittleEndian(byte[] data, int offset) {
        return (data[offset] & 0xFF)
                | (data[offset + 1] & 0xFF) << 8
                | (data[offset + 2] & 0xFF) << 16
                | (data[offset + 3] & 0xFF) << 24;
    }

    private static int readIntBigEndian(byte[] data, int offset) {
        return (data[offset] & 0xFF) << 24
                | (data[offset + 1] & 0xFF) << 16
                | (data[offset + 2] & 0xFF) << 8
                | (data[offset + 3] & 0xFF);
    }

    private static void writeIntLittleEndian(byte[] data, int offset,
            int value) {
        data[offset] = (byte) value;
        data[offset + 1] = (byte) (value >>> 8);
        data[offset + 2] = (byte) (value >>> 16);
        data[offset + 3] = (byte) (value >>> 24);
    }

    private static void writeIntBigEndian(byte[] data, int offset, int value) {
        data[offset] = (byte) (value >>> 24);
        data[offset + 1] = (byte) (value >>> 16);
        data[offset + 2] = (byte) (value >>> 8);
        data[offset + 3] = (byte) value;
    }

    /** AOSP NinePatch.draw: replay through the canvas' patch renderer. */
    public void draw(Canvas canvas, Rect location) {
        draw(canvas, location, mPaint);
    }

    public void draw(Canvas canvas, Rect location, Paint paint) {
        if (canvas == null || location == null) {
            return;
        }
        canvas.drawPatch(this, location, paint);
    }

    public void draw(Canvas canvas, RectF location) {
        if (canvas == null || location == null) {
            return;
        }
        canvas.drawPatch(this, location, mPaint);
    }

    /**
     * Nine-slice (and, with several div pairs, multi-slice) rasterization.
     * Fixed segments keep their source size; the leftover destination space is
     * shared by the stretchable segments in proportion to their source size.
     * Coordinates are floats so a density scale applied by the caller's canvas
     * scales fixed segments exactly like the device renderer.
     */
    void tartineDraw(Canvas canvas, RectF location, Paint paint) {
        if (location.width() <= 0 || location.height() <= 0) {
            return;
        }
        List<Segment> columns = segments(mXDivs, mBitmap.getWidth());
        List<Segment> rows = segments(mYDivs, mBitmap.getHeight());
        layout(columns, location.width());
        layout(rows, location.height());
        // Keep the slice destination edges on device pixel boundaries so
        // adjacent slices meet exactly: antialiased fractional edges would
        // leave a dark seam, and the overlap workaround double-blends
        // translucent artwork into brighter seams. Non-axis-aligned canvases
        // keep the overlap fallback.
        float[] matrix = axisAlignedScale(canvas);
        float[] overlap = matrix == null
                ? sliceOverlap(canvas, location)
                : new float[] {0.0f, 0.0f};
        float overlapX = overlap[0];
        float overlapY = overlap[1];
        Rect source = new Rect();
        RectF destination = new RectF();
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            Segment row = rows.get(rowIndex);
            float top = location.top + row.destinationStart;
            float bottom = location.top + row.destinationEnd
                    + (rowIndex + 1 < rows.size() ? overlapY : 0);
            if (matrix != null) {
                top = snapToDevice(top, matrix[2], matrix[3]);
                bottom = snapToDevice(bottom, matrix[2], matrix[3]);
            }
            for (int columnIndex = 0; columnIndex < columns.size();
                    columnIndex++) {
                Segment column = columns.get(columnIndex);
                if (column.destinationEnd <= column.destinationStart
                        || row.destinationEnd <= row.destinationStart) {
                    continue;
                }
                float left = location.left + column.destinationStart;
                float right = location.left + column.destinationEnd
                        + (columnIndex + 1 < columns.size() ? overlapX : 0);
                if (matrix != null) {
                    left = snapToDevice(left, matrix[0], matrix[1]);
                    right = snapToDevice(right, matrix[0], matrix[1]);
                }
                if (right <= left || bottom <= top) {
                    continue;
                }
                source.set(column.sourceStart, row.sourceStart,
                        column.sourceEnd, row.sourceEnd);
                destination.set(left, top, right, bottom);
                canvas.drawBitmap(mBitmap, source, destination, paint);
            }
        }
    }

    /**
     * The canvas' axis-aligned scale and translation as
     * {@code {scaleX, translateX, scaleY, translateY}}, or null when the
     * matrix rotates/skews or mirrors an axis.
     */
    private static float[] axisAlignedScale(Canvas canvas) {
        Matrix matrix = canvas.getMatrix();
        float[] values = new float[9];
        matrix.getValues(values);
        if (values[1] != 0.0f || values[3] != 0.0f
                || values[0] <= 0.0f || values[4] <= 0.0f) {
            return null;
        }
        return new float[] {values[0], values[2], values[4], values[5]};
    }

    /** Snaps a local canvas coordinate to the nearest whole device pixel. */
    private static float snapToDevice(float local, float scale,
            float translate) {
        return (Math.round(local * scale + translate) - translate) / scale;
    }

    /**
     * How far a slice must extend, in local canvas units, to cover one
     * device pixel of the next slice's antialiased edge. Axis-aligned
     * identity transforms with integral translations already pixel-align
     * every boundary, so no overlap is emitted.
     */
    private static float[] sliceOverlap(Canvas canvas, RectF location) {
        float[] overlap = {0.0f, 0.0f};
        Matrix matrix = canvas.getMatrix();
        float[] values = new float[9];
        matrix.getValues(values);
        if (values[1] != 0.0f || values[3] != 0.0f) {
            return overlap;
        }
        float scaleX = Math.abs(values[0]);
        float scaleY = Math.abs(values[4]);
        if (scaleX > 0.0f
                && (scaleX != 1.0f || !isIntegral(location.left * scaleX
                        + values[2]))) {
            overlap[0] = 1.5f / scaleX;
        }
        if (scaleY > 0.0f
                && (scaleY != 1.0f || !isIntegral(location.top * scaleY
                        + values[5]))) {
            overlap[1] = 1.5f / scaleY;
        }
        return overlap;
    }

    private static boolean isIntegral(float value) {
        return value == (float) Math.rint(value);
    }

    private static List<Segment> segments(int[] divs, int size) {
        List<Segment> result = new ArrayList<>();
        int previous = 0;
        for (int i = 0; i + 1 < divs.length; i += 2) {
            int start = Math.min(divs[i], divs[i + 1]);
            int end = Math.max(divs[i], divs[i + 1]);
            if (start > previous) {
                result.add(new Segment(previous, start, false));
            }
            if (end > start) {
                result.add(new Segment(start, end, true));
            }
            previous = Math.max(previous, end);
        }
        if (previous < size) {
            result.add(new Segment(previous, size, false));
        }
        if (result.isEmpty()) {
            result.add(new Segment(0, size, true));
        }
        return result;
    }

    private static void layout(List<Segment> segments, float destination) {
        int fixed = 0;
        int stretchSource = 0;
        for (Segment segment : segments) {
            int length = segment.sourceEnd - segment.sourceStart;
            if (segment.stretch) {
                stretchSource += length;
            } else {
                fixed += length;
            }
        }
        float stretchDestination = stretchSource == 0 ? 0
                : Math.max(0, destination - fixed);
        float fixedPosition = 0;
        float consumedStretch = 0;
        for (Segment segment : segments) {
            segment.destinationStart = position(fixedPosition, consumedStretch,
                    stretchDestination, stretchSource);
            int length = segment.sourceEnd - segment.sourceStart;
            if (segment.stretch) {
                consumedStretch += length;
            } else {
                fixedPosition += length;
            }
            segment.destinationEnd = position(fixedPosition, consumedStretch,
                    stretchDestination, stretchSource);
        }
    }

    private static float position(float fixedPosition, float consumedStretch,
            float stretchDestination, int stretchSource) {
        return fixedPosition + (stretchSource == 0 ? 0
                : stretchDestination * consumedStretch / stretchSource);
    }

    private static final class Segment {
        final int sourceStart;
        final int sourceEnd;
        final boolean stretch;
        float destinationStart;
        float destinationEnd;

        Segment(int sourceStart, int sourceEnd, boolean stretch) {
            this.sourceStart = sourceStart;
            this.sourceEnd = sourceEnd;
            this.stretch = stretch;
        }
    }

    public Bitmap getBitmap() {
        return mBitmap;
    }

    public int getDensity() {
        return mBitmap.getDensity();
    }

    public int getHeight() {
        return mBitmap.getHeight();
    }

    public String getName() {
        return mSrcName;
    }

    public Paint getPaint() {
        return mPaint;
    }

    public void setPaint(Paint paint) {
        mPaint = paint;
    }

    /** No transparent-region bookkeeping in the shell's chunk model. */
    public final Region getTransparentRegion(Rect bounds) {
        return null;
    }

    public int getWidth() {
        return mBitmap.getWidth();
    }

    public final boolean hasAlpha() {
        return mBitmap.hasAlpha();
    }

    /** AOSP NinePatch.isNinePatchChunk: header sanity check. */
    public static boolean isNinePatchChunk(byte[] chunk) {
        return chunk != null && chunk.length >= HEADER_SIZE && chunk[0] != -1;
    }
}
