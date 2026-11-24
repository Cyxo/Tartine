package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * ViewPropertyAnimator over the shell Choreographer. This is the path
 * androidx.recyclerview's DefaultItemAnimator drives for every item removal
 * ({@code view.animate().setDuration(d).alpha(0).setListener(l).start()}), so
 * the callback ordering and the cancel semantics are asserted explicitly: the
 * listener's onAnimationEnd is what lets RecyclerView finish the removal.
 */
class ViewPropertyAnimatorTest {

    private static final long MS = 1000000L;

    /** Records callback order; extends the adapter like the guest listener. */
    private static final class RecordingListener extends AnimatorListenerAdapter {
        private final List<String> events = new ArrayList<>();

        @Override
        public void onAnimationStart(Animator animation) {
            events.add("start");
        }

        @Override
        public void onAnimationEnd(Animator animation) {
            events.add("end");
        }

        @Override
        public void onAnimationCancel(Animator animation) {
            events.add("cancel");
        }
    }

    private static View newView() {
        return new View(new Context());
    }

    @Test
    void animateHandsOutOneCachedAnimatorPerView() {
        View view = newView();
        assertSame(view.animate(), view.animate());
    }

    @Test
    void alphaInterpolatesAndEndsWithTheListener() {
        View view = newView();
        RecordingListener listener = new RecordingListener();
        view.setAlpha(1f);
        view.animate().setDuration(100).alpha(0f).setListener(listener).start();

        assertEquals(List.of("start"), listener.events,
                "onAnimationStart fires synchronously from start()");
        assertTrue(view.hasTransientState(), "an animating view is transient");

        Choreographer.pumpFrameCallbacks(0);
        assertEquals(1f, view.getAlpha(), 1e-4f, "no elapsed time, no change");
        assertEquals(List.of("start"), listener.events);

        Choreographer.pumpFrameCallbacks(50 * MS);
        assertEquals(0.5f, view.getAlpha(), 1e-4f,
                "accelerate-decelerate is 0.5 halfway through");

        Choreographer.pumpFrameCallbacks(200 * MS);
        assertEquals(0f, view.getAlpha(), 1e-4f, "the final frame lands on target");
        assertEquals(List.of("start", "end"), listener.events);
        assertFalse(view.hasTransientState(), "the end releases transient state");
    }

    @Test
    void byVariantAddsItsDeltaToTheCurrentValue() {
        View view = newView();
        view.setTranslationX(10f);
        view.animate().setDuration(0).translationXBy(5f).start();
        Choreographer.pumpFrameCallbacks(0);
        assertEquals(15f, view.getTranslationX(), 1e-4f);
    }

    @Test
    void pendingPropertiesSurviveAnUnrelatedCancellation() {
        View view = newView();
        RecordingListener listener = new RecordingListener();
        // A running alpha animation, then a chain that touches translationX
        // first: cancelling for alpha must not drop the pending translation.
        view.animate().setDuration(1000).alpha(0f).setListener(listener).start();
        Choreographer.pumpFrameCallbacks(0);

        view.animate().setDuration(0).translationX(7f).alpha(1f).start();
        Choreographer.pumpFrameCallbacks(10 * MS);
        assertEquals(7f, view.getTranslationX(), 1e-4f);
    }

    @Test
    void cancelFiresCancelThenEndAndDropsTheEndAction() {
        View view = newView();
        RecordingListener listener = new RecordingListener();
        List<String> actions = new ArrayList<>();
        view.animate().setDuration(100).alpha(0f).setListener(listener)
                .withEndAction(() -> actions.add("endAction"))
                .start();
        Choreographer.pumpFrameCallbacks(0);

        view.animate().cancel();

        assertEquals(List.of("start", "cancel", "end"), listener.events,
                "ValueAnimator.cancel reports cancel and then end");
        assertTrue(actions.isEmpty(), "a cancelled animation skips its end action");
        assertFalse(view.hasTransientState());
        assertEquals(0, Choreographer.pumpFrameCallbacks(200 * MS),
                "a cancelled animation stops asking for frames");
    }

    @Test
    void endActionRunsOnNaturalEnd() {
        View view = newView();
        List<String> actions = new ArrayList<>();
        view.animate().setDuration(0).alpha(0f)
                .withEndAction(() -> actions.add("endAction"))
                .start();
        Choreographer.pumpFrameCallbacks(0);
        assertEquals(List.of("endAction"), actions);
    }

    @Test
    void startDelayHoldsTheFirstValue() {
        View view = newView();
        view.setAlpha(1f);
        view.animate().setDuration(100).setStartDelay(50).alpha(0f).start();
        Choreographer.pumpFrameCallbacks(0);
        Choreographer.pumpFrameCallbacks(20 * MS);
        assertEquals(1f, view.getAlpha(), 1e-4f, "still inside the start delay");
        Choreographer.pumpFrameCallbacks(200 * MS);
        assertEquals(0f, view.getAlpha(), 1e-4f);
    }

    @Test
    void negativeDurationIsRejected() {
        View view = newView();
        assertThrows(IllegalArgumentException.class,
                () -> view.animate().setDuration(-1));
    }

    @Test
    void listenerCanClearItselfFromOnAnimationEnd() {
        // DefaultItemAnimator$4 does exactly this: setListener(null) and
        // setAlpha(1) inside onAnimationEnd.
        View view = newView();
        view.setAlpha(1f);
        AnimatorListenerAdapter listener = new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                view.animate().setListener(null);
                view.setAlpha(1f);
            }
        };
        view.animate().setDuration(0).alpha(0f).setListener(listener).start();
        Choreographer.pumpFrameCallbacks(0);
        assertEquals(1f, view.getAlpha(), 1e-4f);
        assertFalse(view.hasTransientState());
    }

    @Test
    void transientStateCountsNestedCallers() {
        View view = newView();
        assertFalse(view.hasTransientState());
        view.setHasTransientState(true);
        view.setHasTransientState(true);
        view.setHasTransientState(false);
        assertTrue(view.hasTransientState(), "one caller is still holding it");
        view.setHasTransientState(false);
        assertFalse(view.hasTransientState());
    }

    @Test
    void groupAggregatesChildTransientState() {
        ViewGroup group = new ViewGroup(new Context());
        View child = new View(new Context());
        group.addView(child);
        assertFalse(group.hasTransientState());
        child.setHasTransientState(true);
        assertTrue(group.hasTransientState(), "a transient child marks the group");
        child.setHasTransientState(false);
        assertFalse(group.hasTransientState());
    }
}
