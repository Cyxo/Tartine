package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.os.Looper;
import android.util.StateSet;
import android.view.animation.LinearInterpolator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** View-owned state animator lifecycle and animatable coordinate properties. */
class ViewStateListAnimatorTest {

    private static final long MS = 1000000L;

    @BeforeAll
    static void prepareMainLooper() {
        if (Looper.getMainLooper() == null) {
            Looper.prepareMainLooper();
        }
    }

    private static ObjectAnimator elevationAnimator(View view, float elevation) {
        ObjectAnimator animator =
                ObjectAnimator.ofFloat(view, View.TRANSLATION_Z, elevation);
        animator.setDuration(100).setInterpolator(new LinearInterpolator());
        return animator;
    }

    @Test
    void coordinatePropertiesComposeLayoutBoundsElevationAndTranslation() {
        View view = new View(null);
        view.layout(10, 20, 110, 70);
        view.setElevation(4f);

        View.X.set(view, 25f);
        View.Y.set(view, 35f);
        View.Z.set(view, 9f);

        assertEquals(25f, (Float) View.X.get(view), 0f);
        assertEquals(35f, (Float) View.Y.get(view), 0f);
        assertEquals(9f, (Float) View.Z.get(view), 0f);
        assertEquals(15f, view.getTranslationX(), 0f);
        assertEquals(15f, view.getTranslationY(), 0f);
        assertEquals(5f, view.getTranslationZ(), 0f);
        assertEquals(10, view.getLeft());
        assertEquals(20, view.getTop());
        assertEquals(4f, view.getElevation(), 0f);
    }

    @Test
    void attachSelectsInitialStateAndPressSelectsThePressedAnimator() {
        View view = new View(null);
        ObjectAnimator resting = elevationAnimator(view, 0f);
        ObjectAnimator pressed = elevationAnimator(view, 8f);
        StateListAnimator animator = new StateListAnimator();
        animator.addState(new int[] {StateSet.STATE_PRESSED}, pressed);
        animator.addState(StateSet.WILD_CARD, resting);
        view.setStateListAnimator(animator);

        assertSame(animator, view.getStateListAnimator());
        assertNull(animator.getRunningAnimator());
        ViewRootImpl root = new ViewRootImpl(null);
        root.setView(view);
        assertSame(resting, animator.getRunningAnimator());

        view.setPressed(true);
        assertSame(pressed, animator.getRunningAnimator());
        Choreographer.pumpFrameCallbacks(0);
        Choreographer.pumpFrameCallbacks(100 * MS);
        assertEquals(8f, view.getTranslationZ(), 0f);
    }

    @Test
    void replacingAnimatorDetachesThePreviousTarget() {
        View view = new View(null);
        StateListAnimator first = new StateListAnimator();
        StateListAnimator second = new StateListAnimator();
        view.setStateListAnimator(first);

        view.setStateListAnimator(second);

        assertNull(first.getTarget());
        assertSame(view, second.getTarget());
    }
}
