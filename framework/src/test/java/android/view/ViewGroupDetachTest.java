package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import org.junit.jupiter.api.Test;

/**
 * The detach/attach family. RecyclerView's LayoutManager scraps every child
 * through detachViewFromParent on each update and finally drops the scrapped
 * ones through removeDetachedView, so the two operations must stay distinct:
 * detaching keeps the child on the window, removing takes it off.
 */
class ViewGroupDetachTest {

    /** Records the window-detach dispatch and the group's removal hook. */
    private static final class RecordingView extends View {
        private boolean windowDetached;

        RecordingView(Context context) {
            super(context);
        }

        @Override
        protected void dispatchDetachedFromWindow() {
            windowDetached = true;
            super.dispatchDetachedFromWindow();
        }
    }

    private static ViewGroup newGroup() {
        return new ViewGroup(new Context());
    }

    private static RecordingView childOf(ViewGroup parent) {
        RecordingView child = new RecordingView(new Context());
        parent.addView(child);
        return child;
    }

    @Test
    void detachByIndexDropsTheSlotWithoutLeavingTheWindow() {
        ViewGroup group = newGroup();
        final RecordingView first = childOf(group);
        RecordingView second = childOf(group);

        group.detachViewFromParent(0);

        assertEquals(1, group.getChildCount());
        assertSame(second, group.getChildAt(0));
        assertNull(first.getParent());
        assertEquals(-1, group.indexOfChild(first));
        assertFalse(first.windowDetached,
                "a scrapped child stays attached to the window");
    }

    @Test
    void detachByReferenceUsesTheChildIndex() {
        ViewGroup group = newGroup();
        RecordingView first = childOf(group);
        RecordingView second = childOf(group);

        group.detachViewFromParent(first);

        assertSame(second, group.getChildAt(0));
        assertNull(first.getParent());
    }

    @Test
    void detachRangeIsClampedToTheChildCount() {
        ViewGroup group = newGroup();
        final RecordingView first = childOf(group);
        final RecordingView second = childOf(group);
        final RecordingView third = childOf(group);

        group.detachViewsFromParent(1, 5);

        assertEquals(1, group.getChildCount());
        assertSame(first, group.getChildAt(0));
        assertNull(second.getParent());
        assertNull(third.getParent());
    }

    @Test
    void detachAllEmptiesTheGroup() {
        ViewGroup group = newGroup();
        final RecordingView first = childOf(group);
        final RecordingView second = childOf(group);

        group.detachAllViewsFromParent();

        assertEquals(0, group.getChildCount());
        assertNull(first.getParent());
        assertNull(second.getParent());
        assertFalse(first.windowDetached);
    }

    @Test
    void detachWithBadIndexThrows() {
        ViewGroup group = newGroup();
        assertThrows(IndexOutOfBoundsException.class,
                () -> group.detachViewFromParent(0));
        assertThrows(IndexOutOfBoundsException.class,
                () -> group.detachViewFromParent(new View(new Context())),
                "detaching a view that is not a child has index -1");
    }

    @Test
    void attachPutsDetachedChildBackAtTheIndex() {
        ViewGroup group = newGroup();
        final RecordingView first = childOf(group);
        final RecordingView second = childOf(group);
        group.detachViewFromParent(first);

        group.attachViewToParent(first, 0, first.getLayoutParams());

        assertEquals(2, group.getChildCount());
        assertSame(first, group.getChildAt(0));
        assertSame(second, group.getChildAt(1));
        assertSame(group, first.getParent());
    }

    @Test
    void attachWithNegativeIndexAppends() {
        ViewGroup group = newGroup();
        RecordingView first = childOf(group);
        RecordingView second = childOf(group);
        group.detachViewFromParent(first);

        group.attachViewToParent(first, -1, first.getLayoutParams());

        assertSame(second, group.getChildAt(0));
        assertSame(first, group.getChildAt(1));
    }

    @Test
    void removeDetachedViewTakesTheChildOffTheWindow() {
        View[] removed = new View[1];
        ViewGroup group = new ViewGroup(new Context()) {
            @Override
            public void onViewRemoved(View child) {
                removed[0] = child;
            }
        };
        RecordingView child = childOf(group);
        child.layout(1, 2, 11, 22);
        group.detachViewFromParent(child);

        group.removeDetachedView(child, false);

        assertTrue(child.windowDetached);
        assertEquals(0, child.getLeft());
        assertEquals(0, child.getRight());
        assertNull(child.getParent());
        assertSame(child, removed[0], "the removal hook sees the child");
    }

    @Test
    void toStringReportsClassVisibilityBoundsAndNeverThrows() {
        View view = new View(new Context());
        view.layout(1, 2, 11, 22);
        String text = view.toString();
        assertTrue(text.startsWith("android.view.View{"), text);
        assertTrue(text.contains("1,2-11,22"), text);
        assertTrue(text.contains(" V "), text);

        view.setVisibility(View.GONE);
        assertTrue(view.toString().contains(" G "), view.toString());
    }
}
