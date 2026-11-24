package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Focus visibility: {@code View.hasFocus} reports the view's own focus bit,
 * while {@code ViewGroup.hasFocus} widens it to any descendant — the contract
 * Material's {@code TextInputLayout} reads to pick its focused outline.
 */
class ViewFocusTest {

    private final Context context = new Context();

    @Test
    void hasFocusReportsThisViewsOwnFocusBit() {
        View view = focusable();

        assertFalse(view.hasFocus());
        assertTrue(view.requestFocus());
        assertTrue(view.hasFocus());
        assertTrue(view.isFocused());

        view.clearFocus();
        assertFalse(view.hasFocus());
        assertFalse(view.isFocused());
    }

    @Test
    void groupHasFocusWhileDescendantHoldsFocus() {
        ViewGroup outer = new ViewGroup(context);
        ViewGroup inner = new ViewGroup(context);
        View leaf = focusable();
        inner.addView(leaf);
        outer.addView(inner);

        assertFalse(outer.hasFocus());
        assertTrue(leaf.requestFocus());
        assertTrue(outer.hasFocus());
        assertTrue(inner.hasFocus());

        leaf.clearFocus();
        assertFalse(outer.hasFocus());
        assertFalse(inner.hasFocus());
    }

    @Test
    void focusGainAndLossRefreshChildAndParentDrawableState() {
        List<String> states = new ArrayList<>();
        ViewGroup parent = new ViewGroup(context) {
            @Override
            protected void drawableStateChanged() {
                super.drawableStateChanged();
                states.add("parent:" + hasFocus());
            }
        };
        View child = new View(context) {
            @Override
            protected void drawableStateChanged() {
                super.drawableStateChanged();
                states.add("child:" + isFocused());
            }
        };
        child.setFocusable(true);
        parent.addView(child);

        assertTrue(child.requestFocus());
        assertEquals(List.of("child:true", "parent:true"), states);

        states.clear();
        child.clearFocus();
        assertEquals(List.of("child:false", "parent:false"), states);
    }

    @Test
    void groupHasFocusWhenItHoldsFocusItself() {
        ViewGroup group = new ViewGroup(context);
        group.setFocusable(true);

        assertTrue(group.requestFocus());

        assertTrue(group.hasFocus());
    }

    private View focusable() {
        View view = new View(context);
        view.setFocusable(true);
        return view;
    }
}