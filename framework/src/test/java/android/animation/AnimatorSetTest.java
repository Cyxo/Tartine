package android.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.view.Choreographer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Sequential-stage and concurrent-child behavior of {@link AnimatorSet}. */
class AnimatorSetTest {

    private static final long MS = 1000000L;

    private static final class RecordingListener extends AnimatorListenerAdapter {
        private final String name;
        private final List<String> events;

        RecordingListener(String name, List<String> events) {
            this.name = name;
            this.events = events;
        }

        @Override
        public void onAnimationStart(Animator animation) {
            events.add(name + ":start");
        }

        @Override
        public void onAnimationCancel(Animator animation) {
            events.add(name + ":cancel");
        }

        @Override
        public void onAnimationEnd(Animator animation) {
            events.add(name + ":end");
        }
    }

    private static ValueAnimator animator(String name, long duration,
            List<String> events) {
        ValueAnimator animator = ValueAnimator.ofFloat(new float[] {0f, 1f});
        animator.setDuration(duration);
        animator.addListener(new RecordingListener(name, events));
        return animator;
    }

    @Test
    void withChildrenRunTogetherAndBeforeChildWaitsForTheWholeStage() {
        List<String> events = new ArrayList<>();
        ValueAnimator first = animator("first", 100, events);
        ValueAnimator concurrent = animator("concurrent", 50, events);
        ValueAnimator last = animator("last", 100, events);
        AnimatorSet set = new AnimatorSet();
        set.play(first).with(concurrent).before(last);
        set.addListener(new RecordingListener("set", events));

        set.start();
        Choreographer.pumpFrameCallbacks(0);
        Choreographer.pumpFrameCallbacks(50 * MS);

        assertTrue(first.isRunning());
        assertFalse(concurrent.isRunning());
        assertFalse(last.isStarted());

        Choreographer.pumpFrameCallbacks(100 * MS);
        assertTrue(last.isStarted());
        Choreographer.pumpFrameCallbacks(150 * MS);
        assertTrue(set.isRunning());
        Choreographer.pumpFrameCallbacks(250 * MS);

        assertFalse(set.isRunning());
        assertFalse(set.isStarted());
        assertEquals(List.of("set:start", "first:start", "concurrent:start",
                "concurrent:end", "first:end", "last:start", "last:end",
                "set:end"), events);
    }

    @Test
    void durationIncludesTheLongestChildOfEachStage() {
        List<String> events = new ArrayList<>();
        ValueAnimator first = animator("first", 100, events);
        ValueAnimator concurrent = animator("concurrent", 50, events);
        ValueAnimator last = animator("last", 75, events);
        AnimatorSet set = new AnimatorSet();
        set.play(first).with(concurrent).before(last);

        assertEquals(175, set.getDuration());
        assertEquals(175, set.getTotalDuration());
        assertEquals(100, first.getTotalDuration());
    }

    @Test
    void repeatedPlayReusesTheExistingChildAndStage() {
        List<String> events = new ArrayList<>();
        ValueAnimator first = animator("first", 100, events);
        ValueAnimator concurrent = animator("concurrent", 50, events);
        ValueAnimator last = animator("last", 75, events);
        AnimatorSet set = new AnimatorSet();
        set.play(first).with(concurrent);

        set.play(first).before(last);

        assertEquals(List.of(first, concurrent, last),
                set.getChildAnimations());
        assertEquals(175, set.getDuration());
    }

    @Test
    void cancellationStopsActiveChildrenWithoutStartingLaterStages() {
        List<String> events = new ArrayList<>();
        ValueAnimator first = animator("first", 100, events);
        ValueAnimator last = animator("last", 100, events);
        AnimatorSet set = new AnimatorSet();
        set.playSequentially(first, last);
        set.addListener(new RecordingListener("set", events));

        set.start();
        Choreographer.pumpFrameCallbacks(0);
        set.cancel();

        assertFalse(first.isStarted());
        assertFalse(last.isStarted());
        assertFalse(set.isStarted());
        assertEquals(List.of("set:start", "first:start", "first:cancel",
                "first:end", "set:cancel", "set:end"), events);
        assertEquals(0, Choreographer.pumpFrameCallbacks(200 * MS));
    }
}
