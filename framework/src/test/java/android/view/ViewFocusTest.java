package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.util.StateSet;
import android.widget.CompoundButton;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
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

    @Test
    void touchCompletionFocusesAnEditorWithoutClickingIt() {
        EditText editor = new EditText(context);
        AtomicInteger clicks = new AtomicInteger();
        editor.setOnClickListener(view -> clicks.incrementAndGet());

        assertTrue(editor.dispatchTouchEvent(touch(MotionEvent.ACTION_DOWN)));
        assertFalse(editor.isFocused());
        assertTrue(editor.dispatchTouchEvent(touch(MotionEvent.ACTION_UP)));

        assertTrue(editor.isFocused());
        assertTrue(editor.isFocusableInTouchMode());
        assertFalse(editor.isPressed());
        assertEquals(0, clicks.get(),
                "the tap that acquires editor focus is not also a click");
        assertTrue(IntStream.of(editor.getDrawableState())
                .anyMatch(state -> state == StateSet.STATE_FOCUSED));

        editor.clearFocus();
        assertFalse(IntStream.of(editor.getDrawableState())
                .anyMatch(state -> state == StateSet.STATE_FOCUSED));
    }

    @Test
    void touchClickStillClicksFocusableWidgetOutsideTouchMode() {
        CompoundButton chip = new CompoundButton(context);
        chip.setClickable(true);
        AtomicInteger clicks = new AtomicInteger();
        chip.setOnClickListener(view -> clicks.incrementAndGet());

        chip.dispatchTouchEvent(touch(MotionEvent.ACTION_DOWN));
        chip.dispatchTouchEvent(touch(MotionEvent.ACTION_UP));

        assertEquals(1, clicks.get());
        assertTrue(chip.isChecked());
        assertTrue(chip.isFocusable());
        assertFalse(chip.isFocusableInTouchMode());
        assertFalse(chip.isFocused(),
                "ordinary chip/button clicks must not acquire touch focus");
    }

    @Test
    void requestingFocusTransfersTheWholeParentChain() {
        ViewGroup root = new ViewGroup(context);
        ViewGroup firstBranch = new ViewGroup(context);
        ViewGroup secondBranch = new ViewGroup(context);
        EditText first = new EditText(context);
        EditText second = new EditText(context);
        firstBranch.addView(first);
        secondBranch.addView(second);
        root.addView(firstBranch);
        root.addView(secondBranch);
        List<String> callbacks = new ArrayList<>();
        first.setOnFocusChangeListener((view, focused) ->
                callbacks.add("first:" + focused));
        second.setOnFocusChangeListener((view, focused) ->
                callbacks.add("second:" + focused));

        assertTrue(first.requestFocus());
        assertTrue(second.requestFocus());

        assertFalse(first.isFocused());
        assertTrue(second.isFocused());
        assertEquals(second, root.findFocus());
        assertEquals(secondBranch, root.getFocusedChild());
        assertNull(firstBranch.getFocusedChild());
        assertEquals(second, secondBranch.getFocusedChild());
        assertEquals(List.of("first:true", "first:false", "second:true"),
                callbacks);
    }

    @Test
    void blockedAncestorRejectsFocusWithoutDisturbingCurrentOwner() {
        ViewGroup root = new ViewGroup(context);
        ViewGroup allowed = new ViewGroup(context);
        ViewGroup blocked = new ViewGroup(context);
        EditText first = new EditText(context);
        EditText rejected = new EditText(context);
        allowed.addView(first);
        blocked.addView(rejected);
        root.addView(allowed);
        root.addView(blocked);
        blocked.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        List<String> callbacks = new ArrayList<>();
        rejected.setOnFocusChangeListener((view, focused) ->
                callbacks.add("rejected:" + focused));
        assertTrue(first.requestFocus());

        assertFalse(rejected.requestFocus());

        assertFalse(rejected.isFocused());
        assertSame(first, root.findFocus());
        assertNull(blocked.getFocusedChild());
        assertTrue(callbacks.isEmpty());
    }

    @Test
    void addingAlreadyFocusedBranchEstablishesTheWholeChain() {
        EditText leaf = new EditText(context);
        assertTrue(leaf.requestFocus());
        ViewGroup branch = new ViewGroup(context);
        branch.addView(leaf);
        ViewGroup root = new ViewGroup(context);

        root.addView(branch);

        assertSame(leaf, root.findFocus());
        assertSame(branch, root.getFocusedChild());
        assertSame(leaf, branch.getFocusedChild());
    }

    @Test
    void finalRemovalClearsFocusButUnrelatedRemovalPreservesIt() {
        for (boolean removeAll : new boolean[] {false, true}) {
            FocusTree tree = focusedTree();
            View sibling = focusable();
            tree.root.addView(sibling);
            tree.root.removeView(sibling);
            assertSame(tree.leaf, tree.root.findFocus());

            if (removeAll) {
                tree.root.removeAllViewsInLayout();
            } else {
                tree.root.removeView(tree.branch);
            }

            assertFalse(tree.leaf.isFocused(), "removeAll=" + removeAll);
            assertFalse(tree.root.hasFocus(), "removeAll=" + removeAll);
            assertNull(tree.root.findFocus(), "removeAll=" + removeAll);
            assertNull(tree.root.getFocusedChild(), "removeAll=" + removeAll);
        }
    }

    @Test
    void temporaryDetachPreservesFocusUntilFinalRemoval() {
        FocusTree tree = focusedTree();

        tree.root.detachViewFromParent(tree.branch);
        assertTrue(tree.leaf.isFocused());
        assertSame(tree.leaf, tree.root.findFocus());

        tree.root.attachViewToParent(tree.branch, -1,
                tree.branch.getLayoutParams());
        assertSame(tree.branch, tree.root.getFocusedChild());
        tree.root.detachViewFromParent(tree.branch);
        tree.root.removeDetachedView(tree.branch, false);

        assertFalse(tree.leaf.isFocused());
        assertFalse(tree.root.hasFocus());
        assertNull(tree.root.getFocusedChild());
    }

    @Test
    void hidingFocusedBranchClearsTheAncestorChain() {
        for (int visibility : new int[] {View.INVISIBLE, View.GONE}) {
            FocusTree tree = focusedTree();

            tree.leaf.setVisibility(visibility);

            assertFalse(tree.leaf.isFocused(), "visibility=" + visibility);
            assertFalse(tree.root.hasFocus(), "visibility=" + visibility);
            assertNull(tree.root.findFocus(), "visibility=" + visibility);
        }
    }

    private FocusTree focusedTree() {
        EditText leaf = new EditText(context);
        ViewGroup branch = new ViewGroup(context);
        branch.addView(leaf);
        ViewGroup root = new ViewGroup(context);
        root.addView(branch);
        assertTrue(leaf.requestFocus());
        return new FocusTree(root, branch, leaf);
    }

    private record FocusTree(ViewGroup root, ViewGroup branch, EditText leaf) {
    }

    private static MotionEvent touch(int action) {
        return MotionEvent.obtain(0L, 0L, action, 1f, 1f, 0);
    }

    private View focusable() {
        View view = new View(context);
        view.setFocusable(true);
        return view;
    }
}