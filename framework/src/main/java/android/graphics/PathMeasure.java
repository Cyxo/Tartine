package android.graphics;

import java.awt.geom.FlatteningPathIterator;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import java.util.List;

/**
 * AOSP PathMeasure on the desktop JVM: arc-length measurement of a path's
 * contours, used by chart reveal animations (getSegment) and moving markers
 * (getPosTan).
 *
 * <p>The path's Java2D geometry is flattened into polylines at a quarter-pixel
 * tolerance (Skia measures its flattened path the same way for tangents); each
 * contour keeps its cumulative lengths so position, tangent and substring
 * extraction are exact along the flattened geometry. getSegment writes the
 * sampled polyline into the destination path, with the same one-contour-per-
 * call and startWithMoveTo semantics as Skia.
 */
public class PathMeasure {

    public static final int POSITION_MATRIX_FLAG = 0x01;
    public static final int TANGENT_MATRIX_FLAG = 0x02;

    /** Flattening tolerance in pixels: sub-pixel, so tangents stay smooth. */
    private static final double TOLERANCE = 0.25;

    /** Half-width, in pixels, of the tangent's central difference. */
    private static final float TANGENT_DELTA = 0.5f;

    private List<Contour> contours = List.of();
    private int contourIndex;
    private boolean forceClosed;

    public PathMeasure() {
    }

    public PathMeasure(Path path, boolean forceClosed) {
        setPath(path, forceClosed);
    }

    protected void finalize() throws Throwable {
        super.finalize();
    }

    /** One flattened subpath and its cumulative arc lengths. */
    private static final class Contour {
        private final float[] xs;
        private final float[] ys;
        private final float[] lengths;
        private final boolean closed;

        Contour(float[] xs, float[] ys, float[] lengths, boolean closed) {
            this.xs = xs;
            this.ys = ys;
            this.lengths = lengths;
            this.closed = closed;
        }

        float length() {
            return lengths == null ? 0f : lengths[lengths.length - 1];
        }
    }

    /** AOSP setPath: measure the (forceClosed) path's first contour. */
    public void setPath(Path path, boolean forceClosed) {
        this.forceClosed = forceClosed;
        this.contourIndex = 0;
        if (path == null) {
            contours = List.of();
            return;
        }
        contours = measure(path.tartineGeometry(), forceClosed);
    }

    /** AOSP getLength: the current contour's length, 0 when none. */
    public float getLength() {
        Contour contour = current();
        return contour == null ? 0f : contour.length();
    }

    /** AOSP isClosed: whether the current contour ended with a close. */
    public boolean isClosed() {
        Contour contour = current();
        return contour != null && contour.closed;
    }

    /** AOSP nextContour: advance to the next subpath, false at the end. */
    public boolean nextContour() {
        if (contourIndex + 1 >= contours.size()) {
            contourIndex = contours.size();
            return false;
        }
        contourIndex++;
        return true;
    }

    /**
     * AOSP getPosTan: the point and unit tangent at {@code distance} along the
     * current contour. Distances outside [0, length] clamp to the ends; an
     * empty contour reports false.
     */
    public boolean getPosTan(float distance, float[] pos, float[] tan) {
        Contour contour = current();
        if (contour == null || contour.xs.length == 0) {
            return false;
        }
        float clamped = Math.max(0f, Math.min(distance, contour.length()));
        float x = pointX(contour, clamped);
        float y = pointY(contour, clamped);
        if (pos != null && pos.length >= 2) {
            pos[0] = x;
            pos[1] = y;
        }
        if (tan != null && tan.length >= 2) {
            // Symmetric difference smooths the flattened polyline's steps, so
            // tangents at flats and apexes match the analytic curve closely.
            float length = contour.length();
            float from = Math.max(0f, clamped - TANGENT_DELTA);
            float to = Math.min(length, clamped + TANGENT_DELTA);
            float dx = pointX(contour, to) - pointX(contour, from);
            float dy = pointY(contour, to) - pointY(contour, from);
            float magnitude = (float) Math.hypot(dx, dy);
            tan[0] = magnitude == 0f ? 0f : dx / magnitude;
            tan[1] = magnitude == 0f ? 0f : dy / magnitude;
        }
        return true;
    }

    /**
     * AOSP getMatrix: a matrix translating to the point, rotating the x-axis
     * onto the tangent when TANGENT_MATRIX_FLAG is set.
     */
    public boolean getMatrix(float distance, Matrix matrix, int flags) {
        float[] pos = new float[2];
        float[] tan = new float[2];
        if (!getPosTan(distance, pos, tan)) {
            return false;
        }
        if ((flags & TANGENT_MATRIX_FLAG) != 0) {
            matrix.setValues(new float[] {
                tan[0], -tan[1], pos[0],
                tan[1], tan[0], pos[1],
                0f, 0f, 1f,
            });
        } else {
            matrix.setValues(new float[] {
                1f, 0f, pos[0],
                0f, 1f, pos[1],
                0f, 0f, 1f,
            });
        }
        return true;
    }

    /**
     * AOSP getSegment: append the [startD, stopD] portion of the current
     * contour to {@code dst}. startWithMoveTo starts a new subpath; false
     * connects from dst's current point. Returns false for an empty range.
     */
    public boolean getSegment(float startD, float stopD, Path dst,
            boolean startWithMoveTo) {
        Contour contour = current();
        if (contour == null || contour.xs.length == 0 || dst == null) {
            return false;
        }
        float length = contour.length();
        if (length <= 0f) {
            return false;
        }
        float start = Math.max(0f, Math.min(startD, length));
        float stop = Math.max(0f, Math.min(stopD, length));
        if (start >= stop) {
            return false;
        }
        Path2D.Double segment = new Path2D.Double();
        float[] point = new float[2];
        float[] tangent = new float[2];
        getPosTan(start, point, tangent);
        segment.moveTo(point[0], point[1]);
        for (int i = segmentAt(contour, start) + 1;
                i < contour.xs.length && contour.lengths[i] < stop; i++) {
            segment.lineTo(contour.xs[i], contour.ys[i]);
        }
        getPosTan(stop, point, tangent);
        segment.lineTo(point[0], point[1]);
        // AWT append(connect) inserts a line from dst's current point when
        // connect is true: the inverse of startWithMoveTo.
        dst.tartineAppendShape(segment, !startWithMoveTo);
        return true;
    }

    private Contour current() {
        if (contourIndex < 0 || contourIndex >= contours.size()) {
            return null;
        }
        return contours.get(contourIndex);
    }

    private static int segmentAt(Contour contour, float distance) {
        int low = 0;
        int high = contour.lengths.length - 2;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (contour.lengths[mid] <= distance) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    private static float pointX(Contour contour, float distance) {
        int segment = segmentAt(contour, distance);
        return lerp(contour.xs[segment], contour.xs[segment + 1],
                segmentRatio(contour, segment, distance));
    }

    private static float pointY(Contour contour, float distance) {
        int segment = segmentAt(contour, distance);
        return lerp(contour.ys[segment], contour.ys[segment + 1],
                segmentRatio(contour, segment, distance));
    }

    private static float segmentRatio(Contour contour, int segment,
            float distance) {
        float start = contour.lengths[segment];
        float length = contour.lengths[segment + 1] - start;
        return length <= 0f ? 0f : (distance - start) / length;
    }

    private static float lerp(float from, float to, float ratio) {
        return from + (to - from) * ratio;
    }

    /** Flattens every subpath of {@code geometry} into measured contours. */
    private static List<Contour> measure(Path2D.Double geometry,
            boolean forceClosed) {
        List<Contour> result = new ArrayList<>();
        PathIterator iterator = new FlatteningPathIterator(
                geometry.getPathIterator(null), TOLERANCE);
        List<Float> xs = new ArrayList<>();
        List<Float> ys = new ArrayList<>();
        boolean closed = false;
        boolean open = false;
        float[] coords = new float[6];
        while (!iterator.isDone()) {
            int type = iterator.currentSegment(coords);
            if (type == PathIterator.SEG_MOVETO) {
                if (open) {
                    addContour(result, xs, ys, closed, forceClosed);
                    xs = new ArrayList<>();
                    ys = new ArrayList<>();
                    closed = false;
                }
                xs.add(coords[0]);
                ys.add(coords[1]);
                open = true;
            } else if (type == PathIterator.SEG_LINETO) {
                if (!open) {
                    xs.add(coords[0]);
                    ys.add(coords[1]);
                    open = true;
                } else {
                    xs.add(coords[0]);
                    ys.add(coords[1]);
                }
            } else if (type == PathIterator.SEG_CLOSE) {
                closed = true;
                if (open) {
                    addContour(result, xs, ys, true, true);
                    xs = new ArrayList<>();
                    ys = new ArrayList<>();
                    open = false;
                    closed = false;
                }
            }
            iterator.next();
        }
        if (open) {
            // A trailing contour without a close: forceClosed decides.
            addContour(result, xs, ys, closed, forceClosed);
        }
        return result;
    }

    private static void addContour(List<Contour> result, List<Float> xs,
            List<Float> ys, boolean closed, boolean forceClosed) {
        int size = xs.size();
        if (size < 2) {
            // A lone moveTo has no measurable contour, as in Skia.
            return;
        }
        boolean isClosed = closed || forceClosed;
        int count = size + (isClosed ? 1 : 0);
        float[] px = new float[count];
        float[] py = new float[count];
        for (int i = 0; i < size; i++) {
            px[i] = xs.get(i);
            py[i] = ys.get(i);
        }
        if (count > size) {
            px[size] = px[0];
            py[size] = py[0];
        }
        float[] lengths = new float[count];
        double total = 0.0;
        for (int i = 1; i < count; i++) {
            total += Math.hypot(px[i] - px[i - 1], py[i] - py[i - 1]);
            lengths[i] = (float) total;
        }
        result.add(new Contour(px, py, lengths, isClosed));
    }
}
