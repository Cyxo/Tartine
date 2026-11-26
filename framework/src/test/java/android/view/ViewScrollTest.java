package android.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import org.junit.jupiter.api.Test;

/**
 * AOSP {@code View}'s scroll capability contract. RecyclerView asks the
 * inherited methods while handling a wheel or drag, so a plain view must
 * answer instead of throwing, and a scrollable subclass drives the answer
 * from its compute* metrics.
 */
class ViewScrollTest {

    /** A view whose scroll metrics the test sets directly. */
    private static final class Scrollable extends View {
        int offset;
        int extent;
        int range;

        Scrollable(Context context) {
            super(context);
        }

        @Override
        protected int computeHorizontalScrollExtent() {
            return extent;
        }

        @Override
        protected int computeHorizontalScrollOffset() {
            return offset;
        }

        @Override
        protected int computeHorizontalScrollRange() {
            return range;
        }

        @Override
        protected int computeVerticalScrollExtent() {
            return extent;
        }

        @Override
        protected int computeVerticalScrollOffset() {
            return offset;
        }

        @Override
        protected int computeVerticalScrollRange() {
            return range;
        }
    }

    @Test
    void plainViewCannotScrollInEitherDirection() {
        View view = new View(new Context());

        assertFalse(view.canScrollVertically(-1));
        assertFalse(view.canScrollVertically(1));
        assertFalse(view.canScrollHorizontally(-1));
        assertFalse(view.canScrollHorizontally(1));
    }

    @Test
    void scrollDirectionFollowsOffsetAndRange() {
        Scrollable view = new Scrollable(new Context());
        view.range = 100;
        view.extent = 20;

        view.offset = 0;
        assertFalse(view.canScrollVertically(-1));
        assertFalse(view.canScrollHorizontally(-1));
        assertTrue(view.canScrollVertically(1));
        assertTrue(view.canScrollHorizontally(1));

        view.offset = 78;
        assertTrue(view.canScrollVertically(-1));
        assertTrue(view.canScrollVertically(1));

        view.offset = 79;
        assertTrue(view.canScrollVertically(-1));
        assertFalse(view.canScrollVertically(1),
                "the last pixel of the scroll range is the end");
    }

    @Test
    void contentThatFitsHasNoScrollRange() {
        Scrollable view = new Scrollable(new Context());
        view.range = 100;
        view.extent = 100;

        assertFalse(view.canScrollVertically(-1));
        assertFalse(view.canScrollVertically(1));
        assertFalse(view.canScrollHorizontally(-1));
        assertFalse(view.canScrollHorizontally(1));
    }

    @Test
    void awakenScrollBarsReportsNoScrollbar() {
        View view = new View(new Context());

        assertFalse(view.awakenScrollBars());
        assertFalse(view.awakenScrollBars(0));
        assertFalse(view.awakenScrollBars(0, true));
    }
}
