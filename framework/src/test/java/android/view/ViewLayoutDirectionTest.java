package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import org.junit.jupiter.api.Test;

/** Explicit and inherited layout-direction resolution. */
class ViewLayoutDirectionTest {
    @Test
    void explicitDirectionRefreshesTheView() {
        RecordingView view = new RecordingView(new Context());

        assertEquals(View.LAYOUT_DIRECTION_LTR, view.getLayoutDirection());
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        assertEquals(View.LAYOUT_DIRECTION_RTL, view.getLayoutDirection());
        assertEquals(View.LAYOUT_DIRECTION_RTL, view.lastDirection);

        view.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        assertEquals(View.LAYOUT_DIRECTION_LTR, view.getLayoutDirection());
        assertEquals(View.LAYOUT_DIRECTION_LTR, view.lastDirection);
    }

    @Test
    void inheritFollowsTheParentUntilExplicitlyOverridden() {
        ViewGroup parent = new ViewGroup(new Context()) {
            @Override
            protected void onLayout(boolean changed, int left, int top,
                    int right, int bottom) {
            }
        };
        View child = new View(parent.getContext());
        parent.addView(child);
        parent.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        assertEquals(View.LAYOUT_DIRECTION_RTL, child.getLayoutDirection());

        child.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        assertEquals(View.LAYOUT_DIRECTION_LTR, child.getLayoutDirection());

        child.setLayoutDirection(View.LAYOUT_DIRECTION_INHERIT);
        assertEquals(View.LAYOUT_DIRECTION_RTL, child.getLayoutDirection());
    }

    private static final class RecordingView extends View {
        private int lastDirection = -1;

        RecordingView(Context context) {
            super(context);
        }

        @Override
        public void onRtlPropertiesChanged(int layoutDirection) {
            lastDirection = layoutDirection;
        }
    }
}
