package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import org.junit.jupiter.api.Test;

/**
 * Weighted-child measurement: AOSP defers {@code width=0}/{@code height=0}
 * weighted children to the excess-space pass, so the parent's cross-axis size
 * (and its own wrap-content main-axis size) is only known after that pass.
 */
class LinearLayoutTest {

    /** A leaf with an intrinsic size, like a button's styled minimum. */
    private static final class FixedView extends View {
        private final int desiredWidth;
        private final int desiredHeight;

        FixedView(int width, int height) {
            super(null);
            this.desiredWidth = width;
            this.desiredHeight = height;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(
                    desiredSize(desiredWidth, widthMeasureSpec),
                    desiredSize(desiredHeight, heightMeasureSpec));
        }

        private static int desiredSize(int desired, int spec) {
            int mode = MeasureSpec.getMode(spec);
            int size = MeasureSpec.getSize(spec);
            if (mode == MeasureSpec.MODE_EXACTLY) {
                return size;
            }
            return mode == MeasureSpec.MODE_AT_MOST
                    ? Math.min(desired, size) : desired;
        }
    }

    private static LinearLayout horizontal() {
        LinearLayout layout = new LinearLayout(new Context());
        layout.setOrientation(LinearLayout.HORIZONTAL);
        return layout;
    }

    private static LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(new Context());
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private static void addWeighted(LinearLayout parent, View child,
            int width, int height, float weight) {
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(width, height, weight);
        parent.addView(child, params);
    }

    private static int exactly(int size) {
        return View.MeasureSpec.makeMeasureSpec(size,
                View.MeasureSpec.MODE_EXACTLY);
    }

    private static int atMost(int size) {
        return View.MeasureSpec.makeMeasureSpec(size,
                View.MeasureSpec.MODE_AT_MOST);
    }

    @Test
    void horizontalWeightsStillGiveTheParentTheirHeight() {
        LinearLayout layout = horizontal();
        layout.setPadding(10, 6, 10, 6);
        FixedView first = new FixedView(40, 50);
        FixedView second = new FixedView(40, 70);
        addWeighted(layout, first, 0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        addWeighted(layout, second, 0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);

        layout.measure(exactly(300), atMost(1000));

        assertEquals(300, layout.getMeasuredWidth());
        assertEquals(82, layout.getMeasuredHeight(),
                "tallest weighted child + vertical padding");
        assertEquals(140, first.getMeasuredWidth(),
                "children split the width left after parent padding");
        assertEquals(140, second.getMeasuredWidth());
        assertEquals(50, first.getMeasuredHeight());
        assertEquals(70, second.getMeasuredHeight());
    }

    @Test
    void horizontalWeightsSplitTheRemainingWidth() {
        LinearLayout layout = horizontal();
        FixedView first = new FixedView(10, 20);
        FixedView second = new FixedView(10, 20);
        addWeighted(layout, first, 0, 20, 1f);
        addWeighted(layout, second, 0, 20, 2f);

        layout.measure(exactly(300), exactly(100));

        assertEquals(100, first.getMeasuredWidth());
        assertEquals(200, second.getMeasuredWidth());
        assertEquals(100, layout.getMeasuredHeight());
    }

    @Test
    void verticalWeightsStillGiveTheParentTheirWidth() {
        LinearLayout layout = vertical();
        layout.setPadding(4, 0, 4, 0);
        FixedView first = new FixedView(40, 10);
        FixedView second = new FixedView(80, 10);
        addWeighted(layout, first, LinearLayout.LayoutParams.WRAP_CONTENT,
                0, 1f);
        addWeighted(layout, second, LinearLayout.LayoutParams.WRAP_CONTENT,
                0, 1f);

        layout.measure(atMost(1000), exactly(300));

        assertEquals(88, layout.getMeasuredWidth(),
                "widest weighted child + horizontal padding");
        assertEquals(300, layout.getMeasuredHeight());
        assertEquals(150, first.getMeasuredHeight());
        assertEquals(150, second.getMeasuredHeight());
    }

    @Test
    void verticalWeightsSplitTheRemainingHeight() {
        LinearLayout layout = vertical();
        FixedView first = new FixedView(10, 10);
        final FixedView second = new FixedView(10, 10);
        addWeighted(layout, first, 10, 0, 1f);
        addWeighted(layout, second, 10, 0, 3f);

        layout.measure(exactly(100), exactly(400));

        assertEquals(100, first.getMeasuredHeight());
        assertEquals(300, second.getMeasuredHeight());
        assertEquals(100, layout.getMeasuredWidth());
    }

    @Test
    void weightedRowKeepsUnweightedSiblingsVisible() {
        // activity_debug_console.xml: a 0dp-weighted list above a fixed
        // button bar. The bar must keep its own height and sit below the
        // list, not be squeezed to its padding.
        LinearLayout layout = vertical();
        FixedView list = new FixedView(10, 10);
        FixedView bar = new FixedView(10, 60);
        addWeighted(layout, list, LinearLayout.LayoutParams.MATCH_PARENT,
                0, 1f);
        addWeighted(layout, bar, LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f);

        layout.measure(exactly(480), exactly(960));
        layout.layout(0, 0, 480, 960);

        assertEquals(60, bar.getMeasuredHeight());
        assertEquals(900, list.getMeasuredHeight());
        assertEquals(900, bar.getTop());
        assertEquals(960, bar.getBottom());
    }

    @Test
    void repeatedMeasureDoesNotGrowZeroWidthWeightedChildren() {
        LinearLayout layout = horizontal();
        layout.setPadding(10, 6, 10, 6);
        FixedView clear = new FixedView(40, 50);
        FixedView export = new FixedView(40, 50);
        addWeighted(layout, clear, 0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        addWeighted(layout, export, 0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);

        for (int pass = 0; pass < 3; pass++) {
            layout.requestLayout();
            layout.measure(exactly(300), atMost(1000));
            layout.layout(0, 0, layout.getMeasuredWidth(),
                    layout.getMeasuredHeight());

            assertEquals(140, clear.getMeasuredWidth(),
                    "a deferred child's previous width is not new content");
            assertEquals(140, export.getMeasuredWidth());
            assertEquals(10, clear.getLeft());
            assertEquals(150, export.getLeft());
            assertEquals(290, export.getRight());
        }
    }

    @Test
    void weightedChildrenFollowChangedParentWidths() {
        LinearLayout layout = horizontal();
        layout.setPadding(10, 6, 10, 6);
        FixedView clear = new FixedView(40, 50);
        FixedView export = new FixedView(40, 50);
        addWeighted(layout, clear, 0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        addWeighted(layout, export, 0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);

        for (int width : new int[] {300, 600, 300}) {
            layout.requestLayout();
            layout.measure(exactly(width), atMost(1000));
            layout.layout(0, 0, layout.getMeasuredWidth(),
                    layout.getMeasuredHeight());

            int expected = (width - 20) / 2;
            assertEquals(expected, clear.getWidth());
            assertEquals(expected, export.getWidth());
            assertEquals(width - 10, export.getRight());
        }
    }

    /** A context with an explicit target SDK, independent of global config. */
    private static Context targetContext(int targetSdk) {
        Context context = new Context();
        context.getApplicationInfo().targetSdkVersion = targetSdk;
        return context;
    }

    @Test
    void deferredWeightedWidthCollapsesWhenResizeLeavesNoSpace() {
        LinearLayout layout = new LinearLayout(targetContext(28));
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setPadding(10, 0, 10, 0);
        FixedView child = new FixedView(40, 20);
        addWeighted(layout, child, 0, 20, 1f);
        layout.measure(exactly(300), exactly(20));
        assertEquals(280, child.getMeasuredWidth());

        layout.requestLayout();
        layout.measure(exactly(20), exactly(20));

        assertEquals(0, child.getMeasuredWidth());
    }

    @Test
    void targetBeforePieKeepsWeightedWidthWhenNoExcessRemains() {
        LinearLayout layout = horizontal();
        layout.setPadding(10, 0, 10, 0);
        FixedView child = new FixedView(40, 20);
        addWeighted(layout, child, 0, 20, 1f);
        layout.measure(exactly(300), exactly(20));
        assertEquals(280, child.getMeasuredWidth());

        layout.requestLayout();
        layout.measure(exactly(20), exactly(20));

        assertEquals(40, child.getMeasuredWidth(),
                "pre-P targets skip the weight pass when no excess remains");
    }

    @Test
    void deferredWeightedHeightCollapsesWhenResizeLeavesNoSpace() {
        LinearLayout layout = vertical();
        layout.setPadding(0, 10, 0, 10);
        FixedView child = new FixedView(20, 40);
        addWeighted(layout, child, 20, 0, 1f);
        layout.measure(exactly(20), exactly(300));
        assertEquals(280, child.getMeasuredHeight());

        layout.requestLayout();
        layout.measure(exactly(20), exactly(20));

        assertEquals(0, child.getMeasuredHeight());
    }

    @Test
    void repeatedMeasureDoesNotGrowZeroHeightWeightedChildren() {
        LinearLayout layout = vertical();
        FixedView list = new FixedView(10, 10);
        FixedView bar = new FixedView(10, 60);
        addWeighted(layout, list, LinearLayout.LayoutParams.MATCH_PARENT,
                0, 1f);
        addWeighted(layout, bar, LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f);

        for (int pass = 0; pass < 2; pass++) {
            layout.measure(exactly(480), exactly(960));
            layout.layout(0, 0, 480, 960);

            assertEquals(900, list.getMeasuredHeight(),
                    "a deferred child's previous height is not new content");
            assertEquals(900, bar.getTop());
            assertEquals(960, bar.getBottom());
        }
    }

    @Test
    void weightedChildrenDoNotOverflowTheirParentAfterLayout() {
        LinearLayout layout = horizontal();
        layout.setPadding(10, 6, 10, 6);
        FixedView button = new FixedView(40, 50);
        addWeighted(layout, button, 0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);

        layout.measure(exactly(300), atMost(1000));
        layout.layout(0, 0, layout.getMeasuredWidth(),
                layout.getMeasuredHeight());

        assertEquals(62, layout.getMeasuredHeight());
        assertEquals(6, button.getTop());
        assertEquals(56, button.getBottom());
        assertEquals(layout.getHeight() - 6, button.getBottom());
    }

    @Test
    void verticalChildGravityCentersHorizontally() {
        LinearLayout layout = vertical();
        FixedView child = new FixedView(40, 20);
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(40, 20);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        layout.addView(child, params);

        layout.measure(exactly(300), exactly(100));
        layout.layout(0, 0, 300, 100);

        assertEquals(130, child.getLeft(),
                "layout_gravity centering is applied per child");
        assertEquals(170, child.getRight());
    }

    @Test
    void verticalChildGravityOverridesTheParentGravity() {
        LinearLayout layout = vertical();
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        FixedView centered = new FixedView(40, 20);
        FixedView right = new FixedView(40, 20);
        layout.addView(centered, new LinearLayout.LayoutParams(40, 20));
        LinearLayout.LayoutParams rightParams =
                new LinearLayout.LayoutParams(40, 20);
        rightParams.gravity = Gravity.RIGHT;
        layout.addView(right, rightParams);

        layout.measure(exactly(300), exactly(100));
        layout.layout(0, 0, 300, 100);

        assertEquals(130, centered.getLeft(),
                "a child without layout_gravity follows the parent gravity");
        assertEquals(260, right.getLeft(),
                "an explicit child gravity wins over the parent's");
    }

    @Test
    void verticalChildStaysLeftWithoutAnyGravity() {
        LinearLayout layout = vertical();
        FixedView child = new FixedView(40, 20);
        layout.addView(child, new LinearLayout.LayoutParams(40, 20));

        layout.measure(exactly(300), exactly(100));
        layout.layout(0, 0, 300, 100);

        assertEquals(0, child.getLeft());
        assertEquals(40, child.getRight());
    }

    @Test
    void weightedMatchParentChildrenShrinkInsteadOfCollapsing() {
        LinearLayout layout = vertical();
        FixedView header = new FixedView(10, 60);
        FixedView first = new FixedView(10, 10);
        FixedView footer = new FixedView(10, 60);
        final FixedView second = new FixedView(10, 10);
        layout.addView(header, new LinearLayout.LayoutParams(10, 60));
        addWeighted(layout, first, LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        layout.addView(footer, new LinearLayout.LayoutParams(10, 60));
        addWeighted(layout, second, LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);

        layout.measure(exactly(300), exactly(600));
        layout.layout(0, 0, 300, 600);

        assertEquals(240, first.getMeasuredHeight());
        assertEquals(240, second.getMeasuredHeight(),
                "the second weighted child must not collapse to zero");
        assertEquals(60, first.getTop());
        assertEquals(360, second.getTop());
        assertEquals(600, second.getBottom());
    }

    @Test
    void weightedSiblingKeepsTheFollowingTableVisible() {
        LinearLayout layout = vertical();
        FixedView instrument = new FixedView(480, 900);
        addWeighted(layout, instrument, LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        TableLayout table = new TableLayout(new Context());
        for (int row = 0; row < 3; row++) {
            TableRow tableRow = new TableRow(new Context());
            for (int column = 0; column < 7; column++) {
                tableRow.addView(new FixedView(60, 40),
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.MATCH_PARENT));
            }
            table.addView(tableRow, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        layout.addView(table, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        layout.measure(exactly(480), exactly(960));
        layout.layout(0, 0, 480, 960);

        assertEquals(120, table.getMeasuredHeight(),
                "the wrap-content table keeps its three rows");
        assertEquals(840, instrument.getMeasuredHeight());
        assertEquals(840, table.getTop());
        assertEquals(960, table.getBottom());
    }

    @Test
    void tableColumnsStretchToTheTableWidth() {
        TableLayout table = new TableLayout(new Context());
        table.setStretchAllColumns(true);
        TableRow row = new TableRow(new Context());
        FixedView first = new FixedView(60, 40);
        FixedView second = new FixedView(60, 40);
        row.addView(first, new TableRow.LayoutParams(
                TableRow.LayoutParams.MATCH_PARENT,
                TableRow.LayoutParams.MATCH_PARENT));
        row.addView(second, new TableRow.LayoutParams(
                TableRow.LayoutParams.MATCH_PARENT,
                TableRow.LayoutParams.MATCH_PARENT));
        table.addView(row, new TableLayout.LayoutParams());

        table.measure(exactly(400), exactly(200));
        table.layout(0, 0, 400, 200);

        assertEquals(200, first.getMeasuredWidth());
        assertEquals(200, second.getMeasuredWidth());
        assertEquals(200, second.getLeft());
        assertEquals(40, row.getMeasuredHeight());
        assertEquals(TableLayout.LayoutParams.WRAP_CONTENT,
                new TableLayout.LayoutParams().height);
        assertEquals(TableLayout.LayoutParams.MATCH_PARENT,
                new TableLayout.LayoutParams().width);
    }

    @Test
    void weightedMatchParentRowChildrenShrinkInsteadOfCollapsing() {
        LinearLayout layout = horizontal();
        FixedView start = new FixedView(60, 10);
        FixedView first = new FixedView(10, 10);
        FixedView end = new FixedView(60, 10);
        final FixedView second = new FixedView(10, 10);
        layout.addView(start, new LinearLayout.LayoutParams(60, 10));
        addWeighted(layout, first, LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        layout.addView(end, new LinearLayout.LayoutParams(60, 10));
        addWeighted(layout, second, LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);

        layout.measure(exactly(600), exactly(300));
        layout.layout(0, 0, 600, 300);

        assertEquals(240, first.getMeasuredWidth());
        assertEquals(240, second.getMeasuredWidth());
        assertEquals(60, first.getLeft());
        assertEquals(360, second.getLeft());
        assertEquals(600, second.getRight());
    }
}
