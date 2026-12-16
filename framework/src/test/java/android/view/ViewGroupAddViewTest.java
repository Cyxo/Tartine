package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import android.content.Context;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * AOSP's {@code ViewGroup} addView family funnels every overload through the
 * virtual {@code addView(View, int, LayoutParams)}. Guest widgets rely on it:
 * Material's {@code TextInputLayout} overrides that method to reparent an
 * {@code EditText} into its box, so a bypassed dispatch leaves the edit text
 * laid out beside the outline instead of inside it.
 */
class ViewGroupAddViewTest {

    /** Records the virtual three-arg call before delegating to the base. */
    private static final class RecordingGroup extends ViewGroup {

        final List<View> virtualAdds = new ArrayList<>();

        RecordingGroup(Context context) {
            super(context);
        }

        @Override
        public void addView(View child, int index,
                ViewGroup.LayoutParams params) {
            virtualAdds.add(child);
            super.addView(child, index, params);
        }
    }

    private final Context context = new Context();

    @Test
    void paramsOverloadDispatchesThroughTheVirtualAddView() {
        RecordingGroup group = new RecordingGroup(context);
        View child = new View(context);
        ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(10, 20);

        group.addView(child, params);

        assertEquals(List.of(child), group.virtualAdds);
        assertSame(group, child.getParent());
        assertSame(params, child.getLayoutParams());
    }

    @Test
    void oneArgOverloadReusesTheChildsLayoutParams() {
        RecordingGroup group = new RecordingGroup(context);
        View child = new View(context);
        child.setLayoutParams(new ViewGroup.LayoutParams(7, 9));

        group.addView(child);

        assertEquals(List.of(child), group.virtualAdds);
        assertEquals(7, child.getLayoutParams().width);
        assertEquals(9, child.getLayoutParams().height);
    }

    @Test
    void readingUnsetParamsDoesNotOverrideParentDefaults() {
        FrameLayout group = new FrameLayout(context);
        View child = new View(context);

        assertNull(child.getLayoutParams());
        group.addView(child);

        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT,
                child.getLayoutParams().width);
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT,
                child.getLayoutParams().height);
    }

    @Test
    void indexOverloadKeepsTheRequestedPosition() {
        RecordingGroup group = new RecordingGroup(context);
        View first = new View(context);
        View second = new View(context);

        group.addView(first, new ViewGroup.LayoutParams(1, 1));
        group.addView(second, 0, new ViewGroup.LayoutParams(2, 2));

        assertSame(second, group.getChildAt(0));
        assertSame(first, group.getChildAt(1));
    }

    @Test
    void sizePairOverloadBuildsDefaultParams() {
        RecordingGroup group = new RecordingGroup(context);
        View child = new View(context);

        group.addView(child, 11, 13);

        assertEquals(List.of(child), group.virtualAdds);
        assertEquals(11, child.getLayoutParams().width);
        assertEquals(13, child.getLayoutParams().height);
    }

    @Test
    void hierarchyListenerObservesAddsAndRemovals() {
        ViewGroup group = new ViewGroup(context);
        View child = new View(context);
        List<View> added = new ArrayList<>();
        List<View> removed = new ArrayList<>();
        group.setOnHierarchyChangeListener(
                new ViewGroup.OnHierarchyChangeListener() {
                    @Override
                    public void onChildViewAdded(View parent, View child) {
                        assertSame(group, parent);
                        added.add(child);
                    }

                    @Override
                    public void onChildViewRemoved(View parent, View child) {
                        assertSame(group, parent);
                        removed.add(child);
                    }
                });

        group.addView(child);
        group.removeView(child);

        assertEquals(List.of(child), added);
        assertEquals(List.of(child), removed);
    }

    @Test
    void nullChildIsRejected() {
        RecordingGroup group = new RecordingGroup(context);

        assertThrows(IllegalArgumentException.class, () -> group.addView(null));
        assertThrows(IllegalArgumentException.class,
                () -> group.addView(null, new ViewGroup.LayoutParams(1, 1)));
    }

    @Test
    void findViewTraversesGoneChildren() {
        View child = new View(context);
        child.setId(42);
        child.setTag("needle");
        child.setVisibility(View.GONE);
        ViewGroup group = new ViewGroup(context);
        group.addView(child);

        assertSame(child, group.findViewById(42));
        assertSame(child, group.findViewWithTag("needle"));
    }

    @Test
    void bringToFrontReappendsTheChild() {
        ViewGroup group = new ViewGroup(context);
        View first = new View(context);
        View second = new View(context);
        group.addView(first);
        group.addView(second);

        first.bringToFront();

        assertSame(second, group.getChildAt(0));
        assertSame(first, group.getChildAt(1));
    }
}