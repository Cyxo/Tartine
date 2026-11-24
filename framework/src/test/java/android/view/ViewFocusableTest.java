package android.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.widget.FrameLayout;
import org.junit.jupiter.api.Test;

/**
 * AOSP {@code View#hasFocusable}/{@code hasExplicitFocusable} and
 * {@code ViewGroup}'s descendant-aware override. RecyclerView's layout
 * managers call {@code hasFocusable} while resolving view holders, so the
 * shell must not leave it as a gap.
 */
class ViewFocusableTest {

    private static View focusableView() {
        View view = new View(new Context());
        view.setFocusable(true);
        return view;
    }

    @Test
    void visibleEnabledFocusableViewIsFocusable() {
        assertTrue(focusableView().hasFocusable());
    }

    @Test
    void invisibleOrGoneViewsAreNotFocusable() {
        View view = focusableView();
        view.setVisibility(View.INVISIBLE);
        assertFalse(view.hasFocusable());
        view.setVisibility(View.GONE);
        assertFalse(view.hasFocusable());
    }

    @Test
    void disabledViewsAreNotFocusable() {
        View view = focusableView();
        view.setEnabled(false);
        assertFalse(view.hasFocusable());
    }

    @Test
    void notFocusableViewIsNotFocusable() {
        View view = new View(new Context());
        view.setFocusable(false);
        assertFalse(view.hasFocusable());
    }

    @Test
    void autoFocusableIsExcludedFromExplicitFocusable() {
        View view = new View(new Context());
        view.setFocusable(View.FOCUSABLE_AUTO);

        assertFalse(view.hasExplicitFocusable());
    }

    @Test
    void groupIsFocusableWithFocusableDescendant() {
        ViewGroup group = new FrameLayout(new Context());
        group.addView(focusableView());

        assertTrue(group.hasFocusable());
    }

    @Test
    void groupWithoutFocusableDescendantIsNotFocusable() {
        ViewGroup group = new FrameLayout(new Context());
        View child = new View(new Context());
        child.setFocusable(false);
        group.addView(child);

        assertFalse(group.hasFocusable());
    }

    @Test
    void blockDescendantsHidesTheFocusableChild() {
        ViewGroup group = new FrameLayout(new Context());
        group.addView(focusableView());
        group.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);

        assertFalse(group.hasFocusable());
    }
}
