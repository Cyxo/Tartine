package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import org.junit.jupiter.api.Test;

/**
 * AOSP {@code ViewGroup}'s children-drawing-order flag. CoordinatorLayout
 * reads {@code isChildrenDrawingOrderEnabled()} on every touch intercept, so
 * the flag must exist even when no custom order is installed.
 */
class ViewGroupDrawingOrderTest {

    private static final class Group extends ViewGroup {

        Group(Context context) {
            super(context);
        }

        boolean drawingOrderEnabled() {
            return isChildrenDrawingOrderEnabled();
        }

        void drawingOrderEnabled(boolean enabled) {
            setChildrenDrawingOrderEnabled(enabled);
        }
    }

    private final Context context = new Context();

    @Test
    void customOrderIsOffByDefaultAndTheDefaultOrderIsIdentity() {
        Group group = new Group(context);

        assertFalse(group.drawingOrderEnabled());
        assertEquals(2, group.getChildDrawingOrder(3, 2));
        assertEquals(1, group.getChildDrawingOrder(1));
    }

    @Test
    void enablingTheFlagKeepsTheBaseOrderUnlessSubclassOverridesIt() {
        Group group = new Group(context);
        group.drawingOrderEnabled(true);

        assertTrue(group.drawingOrderEnabled());
        assertEquals(0, group.getChildDrawingOrder(4, 0));
    }
}
