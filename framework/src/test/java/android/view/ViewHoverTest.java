package android.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.util.StateSet;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * Hover state: a clickable view flips {@link View#isHovered()} on hover
 * ENTER/EXIT and publishes {@code state_hovered} to its drawable state (the
 * selector Material's text-field stroke color keys off).
 */
class ViewHoverTest {

    private final Context context = new Context();

    @Test
    void hoverEnterAndExitFlipTheStateAndDrawableState() {
        View view = new View(context);
        view.setClickable(true);

        assertFalse(view.isHovered());
        assertTrue(view.onHoverEvent(hover(MotionEvent.ACTION_HOVER_ENTER)));
        assertTrue(view.isHovered());
        assertTrue(hasHoveredState(view));

        assertTrue(view.onHoverEvent(hover(MotionEvent.ACTION_HOVER_EXIT)));
        assertFalse(view.isHovered());
        assertFalse(hasHoveredState(view));
    }

    @Test
    void hoverMoveKeepsTheStateAndNonHoverableViewsIgnoreHover() {
        View view = new View(context);
        view.setClickable(true);
        assertTrue(view.onHoverEvent(hover(MotionEvent.ACTION_HOVER_ENTER)));
        assertTrue(view.onHoverEvent(hover(MotionEvent.ACTION_HOVER_MOVE)));
        assertTrue(view.isHovered());

        View plain = new View(context);
        assertFalse(plain.onHoverEvent(hover(MotionEvent.ACTION_HOVER_ENTER)));
        assertFalse(plain.isHovered());
    }

    private static boolean hasHoveredState(View view) {
        return IntStream.of(view.getDrawableState())
                .anyMatch(state -> state == StateSet.STATE_HOVERED);
    }

    private static MotionEvent hover(int action) {
        return MotionEvent.obtain(0L, 0L, action, 1f, 1f, 0);
    }
}