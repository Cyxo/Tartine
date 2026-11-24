package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the ported {@link VelocityTracker}: the default LSQ2 estimator
 * recovers a constant velocity, the container's per-action bookkeeping
 * (down-reset, pointer liftoff, stall detection) behaves, and the computed
 * snapshot scales and clamps as {@code computeCurrentVelocity} promises.
 */
class VelocityTrackerTest {

    private static MotionEvent event(long time, int action, float x, float y) {
        return MotionEvent.obtain(0L, time, action, x, y, 0);
    }

    /** A five-step constant-velocity vertical drag (2 px/ms = 2000 px/s). */
    private static VelocityTracker constantVerticalDrag() {
        VelocityTracker tracker = VelocityTracker.obtain();
        tracker.addMovement(event(0, MotionEvent.ACTION_DOWN, 100, 100));
        for (int i = 1; i <= 5; i++) {
            tracker.addMovement(event(i * 10L, MotionEvent.ACTION_MOVE, 100, 100 + i * 20));
        }
        return tracker;
    }

    @Test
    void constantVelocityIsRecovered() {
        VelocityTracker tracker = constantVerticalDrag();

        tracker.computeCurrentVelocity(1000);

        assertEquals(2000f, tracker.getYVelocity(), 0.5f,
                "2 px/ms is 2000 px/s");
        assertEquals(0f, tracker.getXVelocity(), 0.5f,
                "a vertical drag has no horizontal velocity");
    }

    @Test
    void unitsScaleTheComputedVelocity() {
        VelocityTracker tracker = constantVerticalDrag();

        tracker.computeCurrentVelocity(1);

        assertEquals(2f, tracker.getYVelocity(), 0.01f,
                "units=1 reports pixels per millisecond");
    }

    @Test
    void maxVelocityClampsTheEstimate() {
        VelocityTracker tracker = VelocityTracker.obtain();
        tracker.addMovement(event(0, MotionEvent.ACTION_DOWN, 0, 0));
        for (int i = 1; i <= 5; i++) {
            tracker.addMovement(event(i * 10L, MotionEvent.ACTION_MOVE, 0, i * 200));
        }

        tracker.computeCurrentVelocity(1000, 100f);

        assertEquals(100f, tracker.getYVelocity(), 0.001f,
                "20000 px/s is clamped to the 100 px/s maximum");
    }

    @Test
    void velocityReadsZeroBeforeCompute() {
        VelocityTracker tracker = constantVerticalDrag();

        assertEquals(0f, tracker.getYVelocity(),
                "the snapshot is empty until computeCurrentVelocity runs");
    }

    @Test
    void axisVelocityMatchesAxisGetters() {
        VelocityTracker tracker = VelocityTracker.obtain();
        tracker.addMovement(event(0, MotionEvent.ACTION_DOWN, 0, 0));
        for (int i = 1; i <= 5; i++) {
            tracker.addMovement(event(i * 10L, MotionEvent.ACTION_MOVE, i * 30, 0));
        }

        tracker.computeCurrentVelocity(1000);

        assertEquals(3000f, tracker.getAxisVelocity(MotionEvent.AXIS_X), 0.5f);
        assertEquals(tracker.getXVelocity(0), tracker.getAxisVelocity(MotionEvent.AXIS_X, 0));
        assertEquals(0f, tracker.getAxisVelocity(MotionEvent.AXIS_Y), 0.5f);
    }

    @Test
    void snapshotsWithoutDataReadZero() {
        VelocityTracker tracker = VelocityTracker.obtain();

        tracker.computeCurrentVelocity(1000);

        assertEquals(0f, tracker.getXVelocity());
        assertEquals(0f, tracker.getYVelocity());
        assertEquals(0f, tracker.getAxisVelocity(MotionEvent.AXIS_SCROLL));
    }

    @Test
    void downResetsTheCollectedMovement() {
        VelocityTracker tracker = constantVerticalDrag();
        // A new gesture starts with a fresh trace.
        tracker.addMovement(event(60, MotionEvent.ACTION_DOWN, 100, 100));

        tracker.computeCurrentVelocity(1000);

        assertEquals(0f, tracker.getYVelocity(), 0.5f,
                "a lone down sample carries no velocity");
    }

    @Test
    void stallDropsStaleTrace() {
        VelocityTracker tracker = VelocityTracker.obtain();
        tracker.addMovement(event(0, MotionEvent.ACTION_DOWN, 0, 0));
        tracker.addMovement(event(10, MotionEvent.ACTION_MOVE, 0, 20));
        tracker.addMovement(event(20, MotionEvent.ACTION_MOVE, 0, 40));
        // The next sample arrives long after ASSUME_POINTER_STOPPED_TIME.
        tracker.addMovement(event(200, MotionEvent.ACTION_MOVE, 0, 400));

        tracker.computeCurrentVelocity(1000);

        assertEquals(0f, tracker.getYVelocity(), 0.5f,
                "the pre-stall trace is discarded, leaving one sample");
    }

    @Test
    void pointerLiftoffKeepsTheLastVelocity() {
        VelocityTracker tracker = constantVerticalDrag();

        // ACTION_UP adds no sample, so the drag's velocity survives.
        tracker.addMovement(event(60, MotionEvent.ACTION_UP, 100, 200));
        tracker.computeCurrentVelocity(1000);

        assertEquals(2000f, tracker.getYVelocity(), 0.5f);
    }

    @Test
    void recycleClearsTheTrackerForReuse() {
        VelocityTracker tracker = constantVerticalDrag();
        tracker.computeCurrentVelocity(1000);
        assertTrue(tracker.getYVelocity() > 0);

        tracker.recycle();
        tracker.computeCurrentVelocity(1000);

        assertEquals(0f, tracker.getYVelocity(),
                "a recycled tracker starts with no movement");
    }

    @Test
    void axisSupportCoversPlanarAndScrollAxes() {
        VelocityTracker tracker = VelocityTracker.obtain();

        assertTrue(tracker.isAxisSupported(MotionEvent.AXIS_X));
        assertTrue(tracker.isAxisSupported(MotionEvent.AXIS_Y));
        assertTrue(tracker.isAxisSupported(MotionEvent.AXIS_SCROLL));
        assertFalse(tracker.isAxisSupported(MotionEvent.AXIS_Z));
        assertFalse(tracker.isAxisSupported(MotionEvent.AXIS_PRESSURE));
    }

    @Test
    void explicitStrategyIsReported() {
        VelocityTracker tracker = VelocityTracker.obtain(2);

        assertEquals(2, tracker.getStrategyId());
        assertEquals(-1, VelocityTracker.obtain().getStrategyId(),
                "obtain() uses the default strategy");
    }
}
