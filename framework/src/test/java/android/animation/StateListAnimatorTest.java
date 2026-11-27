package android.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.util.StateSet;
import android.view.Choreographer;
import android.view.View;
import android.view.animation.LinearInterpolator;
import org.junit.jupiter.api.Test;

/** State matching, cancellation, cloning, and jump-to-end behavior. */
class StateListAnimatorTest {

    private static final long MS = 1000000L;

    private static ObjectAnimator elevationAnimator(View view, float elevation) {
        ObjectAnimator animator =
                ObjectAnimator.ofFloat(view, View.TRANSLATION_Z, elevation);
        animator.setDuration(100).setInterpolator(new LinearInterpolator());
        return animator;
    }

    @Test
    void changingStateCancelsTheOldAnimatorAndStartsFromTheCurrentValue() {
        View view = new View(null);
        ObjectAnimator pressed = elevationAnimator(view, 8f);
        ObjectAnimator resting = elevationAnimator(view, 0f);
        StateListAnimator animator = new StateListAnimator();
        animator.addState(new int[] {StateSet.STATE_PRESSED}, pressed);
        animator.addState(StateSet.WILD_CARD, resting);
        animator.setTarget(view);

        animator.setState(new int[] {StateSet.STATE_ENABLED});
        assertSame(resting, animator.getRunningAnimator());
        animator.setState(new int[] {StateSet.STATE_ENABLED, StateSet.STATE_PRESSED});
        assertSame(pressed, animator.getRunningAnimator());

        Choreographer.pumpFrameCallbacks(0);
        Choreographer.pumpFrameCallbacks(100 * MS);
        assertEquals(8f, view.getTranslationZ(), 0f);
        assertNull(animator.getRunningAnimator());

        animator.setState(new int[] {StateSet.STATE_ENABLED});
        Choreographer.pumpFrameCallbacks(200 * MS);
        assertEquals(8f, view.getTranslationZ(), 0f);
        Choreographer.pumpFrameCallbacks(250 * MS);
        assertEquals(4f, view.getTranslationZ(), 0f);
        Choreographer.pumpFrameCallbacks(300 * MS);
        assertEquals(0f, view.getTranslationZ(), 0f);
    }

    @Test
    void jumpToCurrentStateAppliesTheFinalPropertyValue() {
        View view = new View(null);
        ObjectAnimator pressed = elevationAnimator(view, 12f);
        StateListAnimator animator = new StateListAnimator();
        animator.addState(StateSet.WILD_CARD, pressed);
        animator.setTarget(view);
        animator.setState(StateSet.WILD_CARD);

        animator.jumpToCurrentState();

        assertEquals(12f, view.getTranslationZ(), 0f);
        assertNull(animator.getRunningAnimator());
    }

    @Test
    void cloneOwnsIndependentAnimatorsAndState() {
        View view = new View(null);
        StateListAnimator original = new StateListAnimator();
        original.addState(StateSet.WILD_CARD, elevationAnimator(view, 5f));

        StateListAnimator clone = original.clone();

        assertNotSame(original.getTuples().get(0).getAnimator(),
                clone.getTuples().get(0).getAnimator());
        clone.setTarget(view);
        clone.setState(StateSet.WILD_CARD);
        assertNull(original.getRunningAnimator());
        assertSame(clone.getTuples().get(0).getAnimator(), clone.getRunningAnimator());
        clone.jumpToCurrentState();
        assertEquals(5f, view.getTranslationZ(), 0f);
    }
}
