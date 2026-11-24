package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import org.junit.jupiter.api.Test;

/**
 * Nested scrolling, ported from AOSP {@code View} (child side) and
 * {@code ViewGroup} (parent side). {@code RecyclerView} drives this path from
 * its touch interceptor via {@code androidx.core.view.NestedScrollingChildHelper},
 * so a plain container that refuses nested scrolling must still answer the
 * whole contract instead of throwing.
 */
class ViewNestedScrollTest {

    /** A parent that cooperates, recording what the child dispatched to it. */
    private static final class CooperatingParent extends ViewGroup {
        boolean acceptChildren;
        int acceptedAxes = -1;
        int stopCount;
        boolean nestedScrollDispatched;
        boolean flingDispatched;
        boolean preFlingDispatched;
        int[] preScrollDelta;

        CooperatingParent(Context context) {
            super(context);
        }

        @Override
        public boolean onStartNestedScroll(View child, View target, int axes) {
            return acceptChildren;
        }

        @Override
        public void onNestedScrollAccepted(View child, View target, int axes) {
            super.onNestedScrollAccepted(child, target, axes);
            acceptedAxes = axes;
        }

        @Override
        public void onNestedPreScroll(View target, int dx, int dy, int[] consumed) {
            preScrollDelta = new int[] {dx, dy};
            // Consume the whole delta.
            if (consumed != null) {
                consumed[0] = dx;
                consumed[1] = dy;
            }
        }

        @Override
        public void onNestedScroll(View target, int dxConsumed, int dyConsumed,
                int dxUnconsumed, int dyUnconsumed) {
            nestedScrollDispatched = true;
        }

        @Override
        public boolean onNestedFling(View target, float velocityX, float velocityY,
                boolean consumed) {
            flingDispatched = true;
            return true;
        }

        @Override
        public boolean onNestedPreFling(View target, float velocityX, float velocityY) {
            preFlingDispatched = true;
            return true;
        }

        @Override
        public void onStopNestedScroll(View target) {
            stopCount++;
            super.onStopNestedScroll(target);
        }
    }

    private final Context context = new Context();

    private static View childOf(ViewGroup parent) {
        View child = new View(parent.getContext());
        parent.addView(child);
        return child;
    }

    @Test
    void plainViewGroupRefusesNestedScroll() {
        ViewGroup parent = new ViewGroup(context);
        assertEquals(0, parent.getNestedScrollAxes());

        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);

        assertFalse(child.startNestedScroll(View.SCROLL_AXIS_VERTICAL),
                "a plain ViewGroup does not accept a nested scroll");
        assertFalse(child.hasNestedScrollingParent());
    }

    @Test
    void cooperatingParentAcceptsTheScroll() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);

        assertSame(parent, child.getParent());
        assertTrue(child.startNestedScroll(View.SCROLL_AXIS_VERTICAL));
        assertTrue(child.hasNestedScrollingParent());
        assertEquals(View.SCROLL_AXIS_VERTICAL, parent.acceptedAxes);
        assertEquals(View.SCROLL_AXIS_VERTICAL, parent.getNestedScrollAxes());
    }

    @Test
    void startingTwiceWhileInProgressIsIdempotent() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);

        assertTrue(child.startNestedScroll(View.SCROLL_AXIS_HORIZONTAL));
        assertTrue(child.startNestedScroll(View.SCROLL_AXIS_HORIZONTAL),
                "an in-progress scroll reports success without re-accepting");
    }

    @Test
    void disabledChildNeverStartsOrDispatches() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);

        assertFalse(child.isNestedScrollingEnabled());
        assertFalse(child.startNestedScroll(View.SCROLL_AXIS_VERTICAL));
        assertFalse(child.dispatchNestedScroll(1, 2, 3, 4, null));
        assertFalse(child.dispatchNestedFling(1f, 2f, false));
        assertFalse(parent.nestedScrollDispatched);
    }

    @Test
    void preScrollForwardsAndReportsConsumedDelta() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);
        child.startNestedScroll(View.SCROLL_AXIS_VERTICAL);

        int[] consumed = new int[2];
        assertTrue(child.dispatchNestedPreScroll(0, 30, consumed, null),
                "the parent consumed the whole delta");
        assertEquals(30, consumed[1]);
    }

    @Test
    void preScrollWithoutConsumedArrayIsSafe() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);
        child.startNestedScroll(View.SCROLL_AXIS_VERTICAL);

        assertTrue(child.dispatchNestedPreScroll(5, 6, null, null));
        assertEquals(5, parent.preScrollDelta[0]);
        assertEquals(6, parent.preScrollDelta[1]);
    }

    @Test
    void scrollAndFlingsReachTheParent() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);
        child.startNestedScroll(View.SCROLL_AXIS_VERTICAL);

        assertTrue(child.dispatchNestedScroll(1, 2, 3, 4, null));
        assertTrue(parent.nestedScrollDispatched);
        assertTrue(child.dispatchNestedFling(10f, 20f, true));
        assertTrue(parent.flingDispatched);
        assertTrue(child.dispatchNestedPreFling(10f, 20f));
        assertTrue(parent.preFlingDispatched);
    }

    @Test
    void zeroDeltaScrollSkipsDispatch() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);
        child.startNestedScroll(View.SCROLL_AXIS_VERTICAL);

        assertFalse(child.dispatchNestedScroll(0, 0, 0, 0, null));
        assertFalse(parent.nestedScrollDispatched);
    }

    @Test
    void stopNotifiesTheParentAndClearsTheAxes() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);
        child.startNestedScroll(View.SCROLL_AXIS_VERTICAL);

        child.stopNestedScroll();

        assertEquals(1, parent.stopCount);
        assertFalse(child.hasNestedScrollingParent());
        assertEquals(0, parent.getNestedScrollAxes());
    }

    @Test
    void disablingStopsAnInProgressScroll() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);
        child.startNestedScroll(View.SCROLL_AXIS_VERTICAL);

        child.setNestedScrollingEnabled(false);

        assertEquals(1, parent.stopCount, "disabling stops the scroll in progress");
        assertFalse(child.hasNestedScrollingParent());
    }

    @Test
    void offsetInWindowIsFilledFromTheViewLocation() {
        CooperatingParent parent = new CooperatingParent(context);
        parent.acceptChildren = true;
        View child = childOf(parent);
        child.setNestedScrollingEnabled(true);
        child.startNestedScroll(View.SCROLL_AXIS_VERTICAL);

        int[] offset = new int[2];
        assertTrue(child.dispatchNestedScroll(1, 2, 3, 4, offset));
        assertEquals(0, offset[0]);
        assertEquals(0, offset[1]);
    }
}
