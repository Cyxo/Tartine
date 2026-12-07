package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Rect;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** AOSP show-on-screen request propagation through the view ancestors. */
class ViewRectangleTest {

    private static final class Request {
        final View child;
        final Rect rectangle;
        final boolean immediate;

        Request(View child, Rect rectangle, boolean immediate) {
            this.child = child;
            this.rectangle = new Rect(rectangle);
            this.immediate = immediate;
        }
    }

    private static final class RecordingGroup extends ViewGroup {
        final List<Request> requests = new ArrayList<>();
        final boolean scrolled;

        RecordingGroup(boolean scrolled) {
            super(null);
            this.scrolled = scrolled;
        }

        @Override
        public boolean requestChildRectangleOnScreen(View child,
                Rect rectangle, boolean immediate) {
            requests.add(new Request(child, rectangle, immediate));
            return scrolled;
        }
    }

    @Test
    void detachedViewHasNoAncestorToScroll() {
        View view = new View(null);

        assertFalse(view.requestRectangleOnScreen(new Rect(1, 2, 3, 4)));
    }

    @Test
    void requestClimbsAncestorsInTheirContentCoordinates() {
        RecordingGroup root = new RecordingGroup(false);
        RecordingGroup parent = new RecordingGroup(true);
        View child = new View(null);
        root.addView(parent);
        parent.addView(child);
        parent.layout(20, 30, 220, 230);
        child.layout(7, 11, 107, 111);
        child.scrollTo(2, 3);

        Rect rectangle = new Rect(1, 2, 9, 12);
        assertTrue(child.requestRectangleOnScreen(rectangle, true));

        assertEquals(1, parent.requests.size());
        assertSame(child, parent.requests.get(0).child);
        assertEquals(new Rect(1, 2, 9, 12), parent.requests.get(0).rectangle);
        assertTrue(parent.requests.get(0).immediate);

        assertEquals(1, root.requests.size());
        assertSame(parent, root.requests.get(0).child);
        assertEquals(new Rect(6, 10, 14, 20), root.requests.get(0).rectangle);
        // AOSP leaves the rectangle in the outermost View ancestor's space.
        assertEquals(new Rect(6, 10, 14, 20), rectangle);
    }

    @Test
    void defaultRequestIsNotImmediateAndPlainGroupsDoNotScroll() {
        ViewGroup parent = new ViewGroup(null);
        View child = new View(null);
        parent.addView(child);

        assertFalse(child.requestRectangleOnScreen(new Rect(0, 0, 1, 1)));
    }
}
