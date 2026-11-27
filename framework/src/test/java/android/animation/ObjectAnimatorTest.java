package android.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.util.Property;
import android.view.Choreographer;
import android.view.animation.LinearInterpolator;
import org.junit.jupiter.api.Test;

/** Float-property animation over the deterministic Choreographer clock. */
class ObjectAnimatorTest {

    private static final long MS = 1000000L;

    public static final class Target {
        private float elevation;

        public float getElevation() {
            return elevation;
        }

        public void setElevation(float elevation) {
            this.elevation = elevation;
        }
    }

    @Test
    void namedPropertyAnimatesAndSingleValueRestartsFromCurrentValue() {
        Target target = new Target();
        target.setElevation(2f);
        ObjectAnimator animator = ObjectAnimator.ofFloat(target, "elevation", 10f);
        animator.setDuration(100).setInterpolator(new LinearInterpolator());

        animator.start();
        Choreographer.pumpFrameCallbacks(0);
        assertEquals(2f, target.getElevation(), 0f);
        Choreographer.pumpFrameCallbacks(50 * MS);
        assertEquals(6f, target.getElevation(), 0f);
        Choreographer.pumpFrameCallbacks(100 * MS);
        assertEquals(10f, target.getElevation(), 0f);

        target.setElevation(4f);
        animator.start();
        Choreographer.pumpFrameCallbacks(200 * MS);
        assertEquals(4f, target.getElevation(), 0f);
        Choreographer.pumpFrameCallbacks(250 * MS);
        assertEquals(7f, target.getElevation(), 0f);
        Choreographer.pumpFrameCallbacks(300 * MS);
        assertEquals(10f, target.getElevation(), 0f);
    }

    @Test
    void explicitPropertyIsUsedForBothEndpoints() {
        Target target = new Target();
        Property<Target, Float> property =
                Property.of(Target.class, Float.class, "elevation");
        ObjectAnimator animator = ObjectAnimator.ofFloat(target, property, 3f, 7f);
        animator.setDuration(0);

        animator.start();
        Choreographer.pumpFrameCallbacks(0);

        assertEquals(7f, target.getElevation(), 0f);
    }
}
