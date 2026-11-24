package android.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.view.Choreographer;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * AOSP parity for the {@code ValueAnimator} interpolator state that
 * Material's elevation animators configure before any frame runs.
 */
class ValueAnimatorTest {

    private static final long MS = 1000000L;

    private static final class RecordingListener extends AnimatorListenerAdapter {
        private final List<String> events = new ArrayList<>();

        @Override
        public void onAnimationStart(Animator animation) {
            events.add("start");
        }

        @Override
        public void onAnimationCancel(Animator animation) {
            events.add("cancel");
        }

        @Override
        public void onAnimationEnd(Animator animation) {
            events.add("end");
        }
    }

    @Test
    void interpolatorDefaultsToAccelerateDecelerate() {
        ValueAnimator animator = new ValueAnimator();

        assertTrue(animator.getInterpolator()
                instanceof AccelerateDecelerateInterpolator);
    }

    @Test
    void setInterpolatorStoresTheCurve() {
        ValueAnimator animator = new ValueAnimator();
        TimeInterpolator linear = new LinearInterpolator();

        animator.setInterpolator(linear);

        assertSame(linear, animator.getInterpolator());
    }

    @Test
    void nullInterpolatorFallsBackToLinear() {
        ValueAnimator animator = new ValueAnimator();
        animator.setInterpolator(new AccelerateDecelerateInterpolator());

        animator.setInterpolator(null);

        assertTrue(animator.getInterpolator() instanceof LinearInterpolator);
    }

    @Test
    void floatValuesInterpolateAndCompleteOnChoreographerFrames() {
        ValueAnimator animator = ValueAnimator.ofFloat(new float[] {2f, 6f});
        animator.setDuration(100).setInterpolator(new LinearInterpolator());
        List<Float> updates = new ArrayList<>();
        animator.addUpdateListener(
                animation -> updates.add((Float) animation.getAnimatedValue()));

        animator.start();
        assertTrue(animator.isRunning());
        assertTrue(animator.isStarted());
        assertTrue(updates.isEmpty(), "start does not synchronously pump a frame");

        Choreographer.pumpFrameCallbacks(0);
        assertEquals(2f, (Float) animator.getAnimatedValue(), 1e-4f);
        assertTrue(animator.isRunning());

        Choreographer.pumpFrameCallbacks(50 * MS);
        assertEquals(4f, (Float) animator.getAnimatedValue(), 1e-4f);
        assertEquals(0.5f, animator.getAnimatedFraction(), 1e-4f);
        assertEquals(50, animator.getCurrentPlayTime());

        Choreographer.pumpFrameCallbacks(100 * MS);
        assertEquals(6f, (Float) animator.getAnimatedValue(), 1e-4f);
        assertEquals(1f, animator.getAnimatedFraction(), 1e-4f);
        assertEquals(List.of(2f, 4f, 6f), updates);
        assertFalse(animator.isRunning());
        assertFalse(animator.isStarted());
        assertEquals(0, Choreographer.pumpFrameCallbacks(200 * MS));
    }

    @Test
    void zeroDurationCompletesOnTheFirstFrame() {
        ValueAnimator animator = ValueAnimator.ofFloat(new float[] {3f, 9f});
        animator.setDuration(0);
        List<Float> updates = new ArrayList<>();
        animator.addUpdateListener(
                animation -> updates.add((Float) animation.getAnimatedValue()));

        animator.start();
        assertTrue(animator.isRunning());
        assertTrue(updates.isEmpty());

        Choreographer.pumpFrameCallbacks(0);
        assertEquals(List.of(9f), updates);
        assertFalse(animator.isRunning());
        assertFalse(animator.isStarted());
    }

    @Test
    void cancellationStopsFramesAndReuseRetainsListeners() {
        ValueAnimator animator = ValueAnimator.ofFloat(new float[] {0f, 10f});
        animator.setDuration(100).setInterpolator(new LinearInterpolator());
        RecordingListener listener = new RecordingListener();
        List<Float> updates = new ArrayList<>();
        animator.addListener(listener);
        animator.addUpdateListener(
                animation -> updates.add((Float) animation.getAnimatedValue()));

        animator.start();
        Choreographer.pumpFrameCallbacks(0);
        Choreographer.pumpFrameCallbacks(25 * MS);
        animator.cancel();

        assertEquals(List.of("start", "cancel", "end"), listener.events);
        assertFalse(animator.isRunning());
        assertFalse(animator.isStarted());
        assertEquals(2.5f, (Float) animator.getAnimatedValue(), 1e-4f);
        assertEquals(0, Choreographer.pumpFrameCallbacks(100 * MS));

        animator.setFloatValues(new float[] {4f, 8f});
        animator.start();
        Choreographer.pumpFrameCallbacks(200 * MS);
        Choreographer.pumpFrameCallbacks(300 * MS);

        assertEquals(List.of("start", "cancel", "end", "start", "end"),
                listener.events);
        assertEquals(List.of(0f, 2.5f, 4f, 8f), updates);
        assertEquals(8f, (Float) animator.getAnimatedValue(), 1e-4f);
        assertFalse(animator.isRunning());
    }

    @Test
    void negativeDurationIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ValueAnimator().setDuration(-1));
    }
}
