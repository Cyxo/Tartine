package android.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import java.util.Arrays;

/**
 * AOSP TableRow (android-14.0.0_r1 core/java/android/widget/TableRow.java):
 * a horizontal LinearLayout whose cells are measured to the column widths
 * the parent {@link TableLayout} computes. Virtual columns map children
 * through their {@link LayoutParams#column}/{@link LayoutParams#span};
 * {@link #getColumnsWidths} measures each cell's intrinsic width, and
 * {@link #measureChildBeforeLayout} then constrains cells to those columns.
 */
public class TableRow extends LinearLayout {
    private int[] mConstrainedColumnWidths;
    private int[] mColumnToChildIndex;

    public TableRow(Context context) {
        this(context, null);
    }

    public TableRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
    }

    @Override
    public void addView(View child) {
        mColumnToChildIndex = null;
        super.addView(child);
    }

    @Override
    public void addView(View child, int index) {
        mColumnToChildIndex = null;
        super.addView(child, index);
    }

    @Override
    public void addView(View child, int width, int height) {
        mColumnToChildIndex = null;
        super.addView(child, width, height);
    }

    @Override
    public void addView(View child, ViewGroup.LayoutParams params) {
        mColumnToChildIndex = null;
        super.addView(child, params);
    }

    /** AOSP TableRow.getVirtualChildCount: columns, including empty cells. */
    public int getVirtualChildCount() {
        mapIndexAndColumns();
        return mColumnToChildIndex.length;
    }

    /** AOSP TableRow.getVirtualChildAt: the child occupying a column. */
    public View getVirtualChildAt(int index) {
        mapIndexAndColumns();
        if (index < 0 || index >= mColumnToChildIndex.length) {
            return null;
        }
        int childIndex = mColumnToChildIndex[index];
        return childIndex < 0 ? null : getChildAt(childIndex);
    }

    /** AOSP mapIndexAndColumns: column -> child index, -1 for empty cells. */
    private void mapIndexAndColumns() {
        if (mColumnToChildIndex != null) {
            return;
        }
        int columns = 0;
        for (int i = 0; i < getChildCount(); i++) {
            LayoutParams params = (LayoutParams) getChildAt(i)
                    .getLayoutParams();
            if (params.column >= columns) {
                columns = params.column;
            }
            columns += params.span;
        }
        int[] map = new int[columns];
        Arrays.fill(map, -1);
        int virtual = 0;
        for (int i = 0; i < getChildCount(); i++) {
            LayoutParams params = (LayoutParams) getChildAt(i)
                    .getLayoutParams();
            if (params.column >= virtual) {
                virtual = params.column;
            }
            for (int j = 0; j < params.span; j++) {
                map[virtual++] = i;
            }
        }
        mColumnToChildIndex = map;
    }

    /** AOSP TableRow.getColumnsWidths: intrinsic width of every column. */
    int[] getColumnsWidths(int widthMeasureSpec, int heightMeasureSpec) {
        int[] widths = new int[getVirtualChildCount()];
        for (int i = 0; i < widths.length; i++) {
            View child = getVirtualChildAt(i);
            if (child == null || child.getVisibility() == GONE) {
                continue;
            }
            LayoutParams params = (LayoutParams) child.getLayoutParams();
            if (params.span != 1) {
                continue;
            }
            int spec;
            switch (params.width) {
                case LayoutParams.WRAP_CONTENT:
                    spec = getChildMeasureSpec(widthMeasureSpec, 0,
                            LayoutParams.WRAP_CONTENT);
                    break;
                case LayoutParams.MATCH_PARENT:
                    spec = MeasureSpec.makeMeasureSpec(
                            MeasureSpec.getSize(heightMeasureSpec),
                            MeasureSpec.UNSPECIFIED);
                    break;
                default:
                    spec = MeasureSpec.makeMeasureSpec(params.width,
                            MeasureSpec.EXACTLY);
            }
            child.measure(spec, spec);
            widths[i] = child.getMeasuredWidth()
                    + params.leftMargin + params.rightMargin;
        }
        return widths;
    }

    /** AOSP TableRow.setColumnsWidthConstraints (package-private). */
    void setColumnsWidthConstraints(int[] columnWidths) {
        if (columnWidths == null
                || columnWidths.length < getVirtualChildCount()) {
            throw new IllegalArgumentException(
                    "columnWidths should be >= getVirtualChildCount()");
        }
        mConstrainedColumnWidths = columnWidths;
    }

    /**
     * AOSP TableRow.measureChildBeforeLayout: constrain each cell to its
     * column (spanning cells sum their columns). Cells always fill the
     * column; their own gravity aligns the content inside it.
     */
    @Override
    void measureChildBeforeLayout(View child, int childIndex,
            int widthMeasureSpec, int totalWidth, int heightMeasureSpec,
            int totalHeight) {
        if (mConstrainedColumnWidths == null) {
            super.measureChildBeforeLayout(child, childIndex, widthMeasureSpec,
                    totalWidth, heightMeasureSpec, totalHeight);
            return;
        }
        LayoutParams params = (LayoutParams) child.getLayoutParams();
        int columnWidth = 0;
        for (int i = 0; i < params.span; i++) {
            columnWidth += mConstrainedColumnWidths[childIndex + i];
        }
        int childWidthSpec = MeasureSpec.makeMeasureSpec(
                Math.max(0, columnWidth - params.leftMargin
                        - params.rightMargin), MeasureSpec.EXACTLY);
        int childHeightSpec = getChildMeasureSpec(heightMeasureSpec,
                mPaddingTop + mPaddingBottom + params.topMargin
                        + params.bottomMargin + totalHeight, params.height);
        child.measure(childWidthSpec, childHeightSpec);
    }

    @Override
    public LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new LayoutParams(getContext(), attrs);
    }

    @Override
    protected ViewGroup.LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams();
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    @Override
    protected ViewGroup.LayoutParams generateLayoutParams(
            ViewGroup.LayoutParams p) {
        return new LayoutParams(p);
    }

    /** AOSP TableRow.LayoutParams: cell column/span plus lenient defaults. */
    public static class LayoutParams extends LinearLayout.LayoutParams {
        public int column = -1;
        public int span = 1;

        public LayoutParams(Context c, AttributeSet attrs) {
            super(c, attrs);
            column = attrs.getAttributeIntValue(
                    "http://schemas.android.com/apk/res/android",
                    "layout_column", -1);
            span = Math.max(1, attrs.getAttributeIntValue(
                    "http://schemas.android.com/apk/res/android",
                    "layout_span", 1));
        }

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, float initWeight) {
            super(w, h, initWeight);
        }

        public LayoutParams() {
            super(MATCH_PARENT, WRAP_CONTENT);
        }

        public LayoutParams(int column) {
            this();
            this.column = column;
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }

        public LayoutParams(ViewGroup.MarginLayoutParams source) {
            super(source);
        }

        /** AOSP: layout_width/layout_height are optional for cells. */
        @Override
        protected void setBaseAttributes(TypedArray a, int widthAttr,
                int heightAttr) {
            width = a.hasValue(widthAttr)
                    ? a.getLayoutDimension(widthAttr, "layout_width")
                    : MATCH_PARENT;
            height = a.hasValue(heightAttr)
                    ? a.getLayoutDimension(heightAttr, "layout_height")
                    : WRAP_CONTENT;
        }
    }
}
