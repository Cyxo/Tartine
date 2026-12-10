package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import org.junit.jupiter.api.Test;

/**
 * The wrapper drawable types inflated from bundled XML: a transition shows one
 * layer at a time, and a rotate drawable forwards its content with a level
 * driven angle.
 */
class WrapperDrawablesTest {

    /** A content drawable that counts how often it is drawn. */
    private static final class CountProbe extends Drawable {
        private int draws;

        @Override
        public void draw(Canvas canvas) {
            draws++;
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    @Test
    void transitionDrawsOnlyTheActiveLayer() {
        CountProbe first = new CountProbe();
        CountProbe second = new CountProbe();
        TransitionDrawable transition = new TransitionDrawable(
                new Drawable[] {first, second});
        transition.setBounds(0, 0, 10, 10);

        transition.draw(new Canvas());
        assertEquals(1, first.draws);
        assertEquals(0, second.draws);

        transition.startTransition(100);
        transition.draw(new Canvas());
        assertEquals(1, first.draws);
        assertEquals(1, second.draws);

        transition.resetTransition();
        transition.draw(new Canvas());
        assertEquals(2, first.draws);
    }

    @Test
    void rotateDrawsItsContentAndRoundTripsDegrees() {
        CountProbe content = new CountProbe();
        RotateDrawable rotate = new RotateDrawable();
        rotate.setDrawable(content);
        rotate.setBounds(0, 0, 20, 10);
        rotate.setFromDegrees(0.0f);
        rotate.setToDegrees(360.0f);
        rotate.setPivotX(0.5f);
        rotate.setPivotY(0.5f);

        rotate.setLevel(5000);
        rotate.draw(new Canvas());

        assertEquals(1, content.draws);
        assertEquals(0.0f, rotate.getFromDegrees());
        assertEquals(360.0f, rotate.getToDegrees());
        assertEquals(0.5f, rotate.getPivotX());
        assertEquals(0.5f, rotate.getPivotY());
    }
}