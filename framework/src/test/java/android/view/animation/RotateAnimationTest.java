package android.view.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Timed interpolation and pivot resolution for legacy view rotation. */
class RotateAnimationTest {

    @Test
    void rotationUsesTimeAndResolvedSelfPivot() {
        RotateAnimation animation = new RotateAnimation(-15.0f, 15.0f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 1.0f);
        animation.setDuration(1000);
        animation.setInterpolator(new LinearInterpolator());
        animation.initialize(100, 200, 400, 400);
        animation.setStartTime(100);
        RecordingListener listener = new RecordingListener();
        animation.setAnimationListener(listener);
        Transformation transformation = new Transformation();

        assertTrue(animation.getTransformation(100, transformation));
        float[] pivot = {50, 200};
        transformation.getMatrix().mapPoints(pivot);
        assertEquals(50, pivot[0], 0.001f);
        assertEquals(200, pivot[1], 0.001f);

        assertTrue(animation.getTransformation(600, transformation));
        assertTrue(transformation.getMatrix().isIdentity(),
                "halfway between -15 and +15 degrees is identity");

        assertFalse(animation.getTransformation(1100, transformation));
        float[] point = {100, 200};
        transformation.getMatrix().mapPoints(point);
        assertEquals(98.296f, point[0], 0.01f);
        assertEquals(212.941f, point[1], 0.01f);
        assertTrue(animation.hasEnded());
        assertEquals(List.of("start", "end"), listener.events);
    }

    private static final class RecordingListener
            implements Animation.AnimationListener {
        private final List<String> events = new ArrayList<>();

        @Override
        public void onAnimationStart(Animation animation) {
            events.add("start");
        }

        @Override
        public void onAnimationEnd(Animation animation) {
            events.add("end");
        }

        @Override
        public void onAnimationRepeat(Animation animation) {
            events.add("repeat");
        }
    }
}
