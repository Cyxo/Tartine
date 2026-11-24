package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import org.junit.jupiter.api.Test;

/** Render-loop seam pins: the dirty surrogate and the layout offset cluster. */
class ViewTest {

    /**
     * A view overriding both background setters the way AOSP's
     * {@code MaterialButton} does: the modern {@code setBackground} forwards
     * to the legacy {@code setBackgroundDrawable}, and the legacy one calls
     * {@code super}. With the wrong delegation direction in {@link View}
     * this recurses forever (a real {@code StackOverflowError} during
     * inflation).
     */
    private static final class DualBackgroundView extends View {
        DualBackgroundView() {
            super(null);
        }

        @Override
        public void setBackground(Drawable background) {
            setBackgroundDrawable(background);
        }

        @Override
        public void setBackgroundDrawable(Drawable background) {
            super.setBackgroundDrawable(background);
        }
    }

    @Test
    void dirtyFlagIsConsumedOncePerTraversal() {
        View view = new View(null);

        assertFalse(view.tartineConsumeDirty());

        view.invalidate();
        assertTrue(view.tartineConsumeDirty());
        assertFalse(view.tartineConsumeDirty());
    }

    @Test
    void layoutOffsetsMoveTheBoundsAndDirtyTheView() {
        View view = new View(null);
        view.layout(0, 0, 100, 50);
        assertFalse(view.tartineConsumeDirty());

        view.offsetLeftAndRight(10);
        view.offsetTopAndBottom(-5);

        assertEquals(10, view.getLeft());
        assertEquals(-5, view.getTop());
        assertEquals(110, view.getRight());
        assertEquals(45, view.getBottom());
        assertTrue(view.tartineConsumeDirty());
    }

    @Test
    void unoffsetDoesNotDirtyTheView() {
        View view = new View(null);
        view.layout(0, 0, 100, 50);
        view.tartineConsumeDirty();

        view.offsetLeftAndRight(0);
        view.offsetTopAndBottom(0);

        assertFalse(view.tartineConsumeDirty());
        assertEquals(0, view.getLeft());
        assertEquals(0, view.getTop());
    }

    @Test
    void backgroundDelegatesToTheLegacySetterWithoutRecursing() {
        DualBackgroundView view = new DualBackgroundView();
        Drawable background = new ColorDrawable(0xFF112233);

        view.setBackground(background);

        assertSame(background, view.getBackground());
    }

    @Test
    void legacySetterIsTheImplementation() {
        DualBackgroundView view = new DualBackgroundView();
        Drawable background = new ColorDrawable(0xFF445566);

        view.setBackgroundDrawable(background);

        assertSame(background, view.getBackground());
    }
}
