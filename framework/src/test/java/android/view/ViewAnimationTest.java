package android.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.view.animation.Animation;
import android.view.animation.RotateAnimation;
import android.view.animation.Transformation;
import org.junit.jupiter.api.Test;

/** View attachment and clearing for the legacy animation API. */
class ViewAnimationTest {

    @Test
    void clearAnimationDoesNotEndAnUnstartedAnimation() {
        View view = new View(new Context());
        Animation animation = new RotateAnimation(0, 90);

        view.startAnimation(animation);

        assertSame(animation, view.getAnimation());
        assertFalse(animation.hasStarted(),
                "START_ON_FIRST_FRAME waits for the drawing timestamp");
        view.clearAnimation();
        assertNull(view.getAnimation());
        assertFalse(animation.hasEnded(),
                "AOSP detach only ends an animation that started");
    }

    @Test
    void clearAnimationEndsStartedAnimation() {
        View view = new View(new Context());
        Animation animation = new RotateAnimation(0, 90);
        animation.setDuration(1000);

        view.startAnimation(animation);
        animation.getTransformation(0, new Transformation());

        assertTrue(animation.hasStarted());
        view.clearAnimation();
        assertNull(view.getAnimation());
        assertTrue(animation.hasEnded());
    }
}
