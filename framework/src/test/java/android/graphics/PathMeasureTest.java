package android.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Skia path-measure semantics the Java2D-backed port emulates: contour arc
 * lengths, clamped position/tangent queries, substring extraction with
 * startWithMoveTo, per-contour iteration and forceClosed handling.
 */
class PathMeasureTest {

    private static final float EPSILON = 0.01f;

    @Test
    void measuresStraightLine() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(10.0f, 0.0f);

        PathMeasure measure = new PathMeasure(path, false);

        assertEquals(10.0f, measure.getLength(), EPSILON);
        assertFalse(measure.isClosed());
    }

    @Test
    void reportsPositionAndTangentOnLine() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(10.0f, 0.0f);
        PathMeasure measure = new PathMeasure(path, false);

        float[] pos = new float[2];
        float[] tan = new float[2];
        assertTrue(measure.getPosTan(2.5f, pos, tan));

        assertEquals(2.5f, pos[0], EPSILON);
        assertEquals(0.0f, pos[1], EPSILON);
        assertEquals(1.0f, tan[0], EPSILON);
        assertEquals(0.0f, tan[1], EPSILON);
    }

    @Test
    void clampsDistancesOutsideTheContour() {
        Path path = new Path();
        path.moveTo(3.0f, 4.0f);
        path.lineTo(9.0f, 4.0f);
        PathMeasure measure = new PathMeasure(path, false);

        float[] pos = new float[2];
        assertTrue(measure.getPosTan(-5.0f, pos, null));
        assertEquals(3.0f, pos[0], EPSILON);
        assertEquals(4.0f, pos[1], EPSILON);

        assertTrue(measure.getPosTan(100.0f, pos, null));
        assertEquals(9.0f, pos[0], EPSILON);
        assertEquals(4.0f, pos[1], EPSILON);
    }

    @Test
    void anEmptyPathHasLengthZeroAndNoPosition() {
        PathMeasure measure = new PathMeasure(new Path(), false);
        assertEquals(0.0f, measure.getLength(), EPSILON);
        assertFalse(measure.getPosTan(0.0f, new float[2], new float[2]));

        measure.setPath(null, false);
        assertEquals(0.0f, measure.getLength(), EPSILON);
        assertFalse(measure.getPosTan(0.0f, new float[2], new float[2]));
    }

    @Test
    void loneMoveToIsNotMeasurable() {
        Path path = new Path();
        path.moveTo(5.0f, 5.0f);

        PathMeasure measure = new PathMeasure(path, false);
        assertEquals(0.0f, measure.getLength(), EPSILON);
        assertFalse(measure.getPosTan(0.0f, new float[2], new float[2]));
    }

    @Test
    void closedContourIncludesTheClosingEdge() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(4.0f, 0.0f);
        path.lineTo(4.0f, 3.0f);
        path.close();

        PathMeasure measure = new PathMeasure(path, false);

        assertEquals(12.0f, measure.getLength(), EPSILON);
        assertTrue(measure.isClosed());
    }

    @Test
    void forceClosedAddsTheClosingEdgeToAnOpenContour() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(4.0f, 0.0f);
        path.lineTo(4.0f, 3.0f);

        PathMeasure open = new PathMeasure(path, false);
        assertEquals(7.0f, open.getLength(), EPSILON);
        assertFalse(open.isClosed());

        PathMeasure forced = new PathMeasure(path, true);
        assertEquals(12.0f, forced.getLength(), EPSILON);
        assertTrue(forced.isClosed());
    }

    @Test
    void iteratesContours() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(4.0f, 0.0f);
        path.moveTo(10.0f, 10.0f);
        path.lineTo(10.0f, 13.0f);

        PathMeasure measure = new PathMeasure(path, false);
        assertEquals(4.0f, measure.getLength(), EPSILON);

        assertTrue(measure.nextContour());
        assertEquals(3.0f, measure.getLength(), EPSILON);
        float[] pos = new float[2];
        assertTrue(measure.getPosTan(1.0f, pos, null));
        assertEquals(10.0f, pos[0], EPSILON);
        assertEquals(11.0f, pos[1], EPSILON);

        assertFalse(measure.nextContour());
        assertEquals(0.0f, measure.getLength(), EPSILON);
        assertFalse(measure.getPosTan(0.0f, new float[2], null));
    }

    @Test
    void measuresCubicCurve() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.cubicTo(0.0f, 10.0f, 10.0f, 10.0f, 10.0f, 0.0f);

        PathMeasure measure = new PathMeasure(path, false);
        float length = measure.getLength();
        assertTrue(length > 10.0f, "curve must exceed its chord, was " + length);

        float[] pos = new float[2];
        float[] tan = new float[2];
        assertTrue(measure.getPosTan(length / 2.0f, pos, tan));
        assertEquals(5.0f, pos[0], 0.1f);
        assertEquals(7.5f, pos[1], 0.1f);
        assertEquals(1.0f, tan[0], 0.05f);
        assertEquals(0.0f, tan[1], 0.1f);
    }

    @Test
    void getSegmentCopiesTheRequestedRange() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(10.0f, 0.0f);
        PathMeasure measure = new PathMeasure(path, false);

        Path segment = new Path();
        assertTrue(measure.getSegment(2.0f, 5.0f, segment, true));

        PathMeasure segmentMeasure = new PathMeasure(segment, false);
        assertEquals(3.0f, segmentMeasure.getLength(), EPSILON);
        float[] pos = new float[2];
        assertTrue(segmentMeasure.getPosTan(0.0f, pos, null));
        assertEquals(2.0f, pos[0], EPSILON);
    }

    @Test
    void getSegmentConnectsToTheDestinationWithoutMoveTo() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(10.0f, 0.0f);
        PathMeasure measure = new PathMeasure(path, false);

        Path destination = new Path();
        destination.moveTo(0.0f, 5.0f);
        assertTrue(measure.getSegment(5.0f, 10.0f, destination, false));

        PathMeasure connected = new PathMeasure(destination, false);
        // A connecting line from (0, 5) to the range start (5, 0), then 5 px.
        assertEquals((float) Math.hypot(5.0, 5.0) + 5.0f,
                connected.getLength(), 0.05f);
    }

    @Test
    void getSegmentRejectsAnEmptyRange() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(10.0f, 0.0f);
        PathMeasure measure = new PathMeasure(path, false);

        Path segment = new Path();
        assertFalse(measure.getSegment(5.0f, 5.0f, segment, true));
        assertTrue(segment.isEmpty());
    }

    @Test
    void getMatrixTranslatesToThePoint() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(10.0f, 0.0f);
        PathMeasure measure = new PathMeasure(path, false);

        Matrix matrix = new Matrix();
        assertTrue(measure.getMatrix(4.0f, matrix,
                PathMeasure.POSITION_MATRIX_FLAG));

        float[] point = {0.0f, 0.0f};
        matrix.mapPoints(point);
        assertEquals(4.0f, point[0], EPSILON);
        assertEquals(0.0f, point[1], EPSILON);
    }

    @Test
    void getMatrixRotatesOntoTangent() {
        Path path = new Path();
        path.moveTo(0.0f, 0.0f);
        path.lineTo(10.0f, 10.0f);
        PathMeasure measure = new PathMeasure(path, false);

        Matrix matrix = new Matrix();
        assertTrue(measure.getMatrix(0.0f, matrix,
                PathMeasure.POSITION_MATRIX_FLAG | PathMeasure.TANGENT_MATRIX_FLAG));

        float[] points = {0.0f, 0.0f, 1.0f, 0.0f};
        matrix.mapPoints(points);
        assertEquals(0.0f, points[0], EPSILON);
        assertEquals(0.0f, points[1], EPSILON);
        float invSqrt2 = (float) (1.0 / Math.sqrt(2.0));
        assertEquals(invSqrt2, points[2], EPSILON);
        assertEquals(invSqrt2, points[3], EPSILON);
    }

    @Test
    void setPathResetsContourIteration() {
        Path first = new Path();
        first.moveTo(0.0f, 0.0f);
        first.lineTo(4.0f, 0.0f);
        first.moveTo(0.0f, 10.0f);
        first.lineTo(0.0f, 13.0f);

        PathMeasure measure = new PathMeasure(first, false);
        assertTrue(measure.nextContour());

        Path second = new Path();
        second.moveTo(0.0f, 0.0f);
        second.lineTo(7.0f, 0.0f);
        measure.setPath(second, false);

        assertEquals(7.0f, measure.getLength(), EPSILON);
        assertFalse(measure.nextContour());
    }
}
