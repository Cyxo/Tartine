package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.SparseArray;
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

    private static final class StatefulView extends View {
        private int value;

        StatefulView() {
            super(null);
        }

        @Override
        protected Parcelable onSaveInstanceState() {
            Bundle state = (Bundle) super.onSaveInstanceState();
            state.putInt("value", value);
            return state;
        }

        @Override
        protected void onRestoreInstanceState(Parcelable state) {
            value = ((Bundle) state).getInt("value");
        }
    }

    /** A background drawable with padding and intrinsic minimum size. */
    private static final class PaddedDrawable extends Drawable {
        private final Rect padding;
        private final int width;
        private final int height;

        PaddedDrawable(int left, int top, int right, int bottom,
                int width, int height) {
            padding = new Rect(left, top, right, bottom);
            this.width = width;
            this.height = height;
        }

        @Override
        public void draw(Canvas canvas) {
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

        @Override
        public boolean getPadding(Rect outPadding) {
            outPadding.set(padding);
            return !padding.isEmpty();
        }

        @Override
        public int getIntrinsicWidth() {
            return width;
        }

        @Override
        public int getIntrinsicHeight() {
            return height;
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
    void fitsSystemWindowsRetainsTheDeclaredPolicy() {
        View view = new View(null);

        assertFalse(view.getFitsSystemWindows());

        view.setFitsSystemWindows(true);

        assertTrue(view.getFitsSystemWindows());
    }

    @Test
    void instanceStateSaveFlagsDefaultOnAndRetainUpdates() {
        View view = new View(null);

        assertTrue(view.isSaveEnabled());
        assertTrue(view.isSaveFromParentEnabled());

        view.setSaveEnabled(false);
        view.setSaveFromParentEnabled(false);

        assertFalse(view.isSaveEnabled());
        assertFalse(view.isSaveFromParentEnabled());
    }

    @Test
    void hierarchyStateRoundTripsThroughChildrenAndHonorsOptOut() {
        ViewGroup parent = new ViewGroup(null);
        StatefulView child = new StatefulView();
        child.setId(42);
        child.value = 17;
        parent.addView(child);
        SparseArray<Parcelable> state = new SparseArray<>();

        parent.saveHierarchyState(state);
        child.value = 0;
        parent.restoreHierarchyState(state);

        assertEquals(17, child.value);

        child.setSaveFromParentEnabled(false);
        SparseArray<Parcelable> disabled = new SparseArray<>();
        parent.saveHierarchyState(disabled);
        assertFalse(disabled.contains(42));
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

    @Test
    void backgroundPromotesPaddingAndExplicitPaddingWins() {
        View view = new View(null);
        PaddedDrawable background = new PaddedDrawable(4, 6, 8, 10, 80, 20);

        view.setBackgroundDrawable(background);

        assertEquals(4, view.getPaddingLeft());
        assertEquals(6, view.getPaddingTop());
        assertEquals(8, view.getPaddingRight());
        assertEquals(10, view.getPaddingBottom());

        view.setPadding(1, 2, 3, 4);
        assertEquals(1, view.getPaddingLeft());
        assertEquals(2, view.getPaddingTop());
        assertEquals(3, view.getPaddingRight());
        assertEquals(4, view.getPaddingBottom());

        view.setBackgroundDrawable(null);
        assertNull(view.getBackground());
        assertEquals(1, view.getPaddingLeft(),
                "removing a background leaves the current padding untouched");
        assertEquals(4, view.getPaddingBottom());
    }

    @Test
    void backgroundMinimumSizeSizesAnUnconstrainedView() {
        View view = new View(null);
        PaddedDrawable background = new PaddedDrawable(0, 0, 0, 0, 80, 20);
        view.setBackgroundDrawable(background);
        int unspecified = View.MeasureSpec.makeMeasureSpec(0,
                View.MeasureSpec.MODE_UNSPECIFIED);

        view.measure(unspecified, unspecified);
        assertEquals(80, view.getMeasuredWidth());
        assertEquals(20, view.getMeasuredHeight());

        view.setBackgroundDrawable(null);
        view.measure(unspecified, unspecified);
        assertEquals(0, view.getMeasuredWidth(),
                "removing the background requests a fresh measurement");
        assertEquals(0, view.getMeasuredHeight());
    }
}
