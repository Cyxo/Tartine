package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.view.View;
import android.widget.RelativeLayout.LayoutParams;
import org.junit.jupiter.api.Test;

/** Sibling, parent and RTL positioning for {@link RelativeLayout}. */
class RelativeLayoutTest {
    private final Context context = new Context();

    @Test
    void siblingRulesResolveForwardReferencesAndLinkedBounds() {
        final RelativeLayout parent = new RelativeLayout(context);
        final FixedView icon = view(41, 20, 20);
        final FixedView title = view(42, 60, 20);
        final FixedView description = view(43, 80, 10);
        LayoutParams titleParams = params(title);
        titleParams.addRule(LayoutParams.RIGHT_OF, 41);
        titleParams.addRule(LayoutParams.ALIGN_TOP, 41);
        LayoutParams descriptionParams = params(description);
        descriptionParams.addRule(LayoutParams.RIGHT_OF, 41);
        descriptionParams.addRule(LayoutParams.BELOW, 42);
        // Deliberately add the anchor last: rules must not depend on XML order.
        parent.addView(title);
        parent.addView(description);
        parent.addView(icon);

        measure(parent, 300, 300, View.MeasureSpec.AT_MOST,
                View.MeasureSpec.AT_MOST);
        parent.layout(0, 0, parent.getMeasuredWidth(),
                parent.getMeasuredHeight());

        assertEquals(100, parent.getMeasuredWidth());
        assertEquals(30, parent.getMeasuredHeight());
        assertBounds(icon, 0, 0, 20, 20);
        assertBounds(title, 20, 0, 80, 20);
        assertBounds(description, 20, 20, 100, 30);
    }

    @Test
    void parentAlignmentAndMarginsApplyInsideThePaddedFrame() {
        RelativeLayout parent = new RelativeLayout(context);
        parent.setPadding(5, 10, 15, 20);
        FixedView corner = view(41, 20, 10);
        LayoutParams cornerParams = params(corner);
        cornerParams.addRule(LayoutParams.ALIGN_PARENT_RIGHT);
        cornerParams.addRule(LayoutParams.ALIGN_PARENT_BOTTOM);
        cornerParams.rightMargin = 7;
        cornerParams.bottomMargin = 5;
        FixedView center = view(42, 10, 10);
        params(center).addRule(LayoutParams.CENTER_IN_PARENT);
        parent.addView(corner);
        parent.addView(center);

        measure(parent, 200, 100, View.MeasureSpec.EXACTLY,
                View.MeasureSpec.EXACTLY);
        parent.layout(0, 0, 200, 100);

        assertBounds(corner, 158, 65, 178, 75);
        assertBounds(center, 90, 40, 100, 50);
    }

    @Test
    void startAndEndRulesResolveAgainstRtl() {
        RelativeLayout parent = new RelativeLayout(context);
        parent.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        FixedView icon = view(41, 20, 20);
        params(icon).addRule(LayoutParams.ALIGN_PARENT_START);
        FixedView title = view(42, 60, 20);
        params(title).addRule(LayoutParams.END_OF, 41);
        parent.addView(icon);
        parent.addView(title);

        measure(parent, 200, 100, View.MeasureSpec.EXACTLY,
                View.MeasureSpec.EXACTLY);
        parent.layout(0, 0, 200, 100);

        assertBounds(icon, 180, 0, 200, 20);
        assertBounds(title, 120, 0, 180, 20);
    }

    private LayoutParams params(View view) {
        LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT);
        view.setLayoutParams(params);
        return params;
    }

    private FixedView view(int id, int width, int height) {
        FixedView view = new FixedView(context, width, height);
        view.setId(id);
        return view;
    }

    private static void measure(RelativeLayout parent, int width, int height,
            int widthMode, int heightMode) {
        parent.measure(View.MeasureSpec.makeMeasureSpec(width, widthMode),
                View.MeasureSpec.makeMeasureSpec(height, heightMode));
    }

    private static void assertBounds(View view, int left, int top,
            int right, int bottom) {
        assertEquals(left, view.getLeft(), "left");
        assertEquals(top, view.getTop(), "top");
        assertEquals(right, view.getRight(), "right");
        assertEquals(bottom, view.getBottom(), "bottom");
    }

    private static final class FixedView extends View {
        private final int width;
        private final int height;

        FixedView(Context context, int width, int height) {
            super(context);
            this.width = width;
            this.height = height;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(width, height);
        }
    }
}
