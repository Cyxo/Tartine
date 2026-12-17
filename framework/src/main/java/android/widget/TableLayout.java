package android.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import java.util.HashSet;
import java.util.Set;

/**
 * AOSP TableLayout (android-14.0.0_r1
 * core/java/android/widget/TableLayout.java): a vertical LinearLayout of
 * rows whose columns are sized from the widest cell, then shrunk or
 * stretched to the table width. {@code stretchColumns}/{@code shrinkColumns}
 * accept {@code "*"} for every column or a comma-separated index list.
 */
public class TableLayout extends LinearLayout {
    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";

    private boolean mShrinkAllColumns;
    private boolean mStretchAllColumns;
    private final Set<Integer> mShrinkableColumns = new HashSet<>();
    private final Set<Integer> mStretchableColumns = new HashSet<>();
    private int[] mMaxWidths;

    public TableLayout(Context context) {
        this(context, null);
    }

    public TableLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        String shrink = attrs == null ? null
                : attrs.getAttributeValue(ANDROID_NS, "shrinkColumns");
        if (shrink != null) {
            if (shrink.startsWith("*")) {
                mShrinkAllColumns = true;
            } else {
                parseColumns(shrink, mShrinkableColumns);
            }
        }
        String stretch = attrs == null ? null
                : attrs.getAttributeValue(ANDROID_NS, "stretchColumns");
        if (stretch != null) {
            if (stretch.startsWith("*")) {
                mStretchAllColumns = true;
            } else {
                parseColumns(stretch, mStretchableColumns);
            }
        }
    }

    /** AOSP parseColumns: comma-separated column indexes. */
    private static void parseColumns(String columns, Set<Integer> target) {
        for (String part : columns.split("\\s*,\\s*")) {
            try {
                target.add(Integer.valueOf(part));
            } catch (NumberFormatException ignored) {
                // AOSP ignores malformed entries as well.
            }
        }
    }

    public void setColumnCollapsed(int columnIndex, boolean isCollapsed) {
    }

    public void setColumnStretchable(int columnIndex, boolean isStretchable) {
        if (isStretchable) {
            mStretchableColumns.add(columnIndex);
        } else {
            mStretchableColumns.remove(columnIndex);
        }
    }

    public void setColumnShrinkable(int columnIndex, boolean isShrinkable) {
        if (isShrinkable) {
            mShrinkableColumns.add(columnIndex);
        } else {
            mShrinkableColumns.remove(columnIndex);
        }
    }

    public void setShrinkAllColumns(boolean shrinkAllColumns) {
        mShrinkAllColumns = shrinkAllColumns;
    }

    public boolean isShrinkAllColumns() {
        return mShrinkAllColumns;
    }

    public void setStretchAllColumns(boolean stretchAllColumns) {
        mStretchAllColumns = stretchAllColumns;
    }

    public boolean isStretchAllColumns() {
        return mStretchAllColumns;
    }

    /** AOSP measureVertical: columns first, then the linear pass. */
    @Override
    void measureVertical(int widthMeasureSpec, int heightMeasureSpec) {
        findLargestCells(widthMeasureSpec, heightMeasureSpec);
        shrinkAndStretchColumns(widthMeasureSpec);
        super.measureVertical(widthMeasureSpec, heightMeasureSpec);
    }

    /** AOSP findLargestCells: widest intrinsic cell per column. */
    private void findLargestCells(int widthMeasureSpec, int heightMeasureSpec) {
        mMaxWidths = null;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE
                    || !(child instanceof TableRow row)) {
                continue;
            }
            // AOSP forces every row's height to WRAP_CONTENT here.
            row.getLayoutParams().height = LayoutParams.WRAP_CONTENT;
            int[] widths = row.getColumnsWidths(widthMeasureSpec,
                    heightMeasureSpec);
            if (mMaxWidths == null) {
                mMaxWidths = widths.clone();
                continue;
            }
            int[] previous = mMaxWidths;
            mMaxWidths = new int[Math.max(previous.length, widths.length)];
            for (int column = 0; column < mMaxWidths.length; column++) {
                int oldWidth = column < previous.length ? previous[column] : 0;
                int newWidth = column < widths.length ? widths[column] : 0;
                mMaxWidths[column] = Math.max(oldWidth, newWidth);
            }
        }
    }

    /** AOSP shrinkAndStretchColumns: redistribute slack or overflow. */
    private void shrinkAndStretchColumns(int widthMeasureSpec) {
        if (mMaxWidths == null) {
            return;
        }
        int totalWidth = 0;
        for (int width : mMaxWidths) {
            totalWidth += width;
        }
        int size = MeasureSpec.getSize(widthMeasureSpec)
                - mPaddingLeft - mPaddingRight;
        if (totalWidth > size
                && (mShrinkAllColumns || !mShrinkableColumns.isEmpty())) {
            mutateColumnsWidth(mShrinkableColumns, mShrinkAllColumns, size,
                    totalWidth);
        } else if (totalWidth < size
                && (mStretchAllColumns || !mStretchableColumns.isEmpty())) {
            mutateColumnsWidth(mStretchableColumns, mStretchAllColumns, size,
                    totalWidth);
        }
    }

    /** AOSP mutateColumnsWidth: share the delta over the marked columns. */
    private void mutateColumnsWidth(Set<Integer> columns, boolean allColumns,
            int size, int totalWidth) {
        int count = allColumns ? mMaxWidths.length : columns.size();
        if (count == 0) {
            return;
        }
        int extraSpace = (size - totalWidth) / count;
        for (int i = 0; i < getChildCount(); i++) {
            if (getChildAt(i) instanceof TableRow row) {
                row.forceLayout();
            }
        }
        for (int column = 0; column < mMaxWidths.length; column++) {
            if (allColumns || columns.contains(column)) {
                mMaxWidths[column] += extraSpace;
            }
        }
    }

    /** AOSP: rows are measured with the computed column constraints. */
    @Override
    void measureChildBeforeLayout(View child, int childIndex,
            int widthMeasureSpec, int totalWidth, int heightMeasureSpec,
            int totalHeight) {
        if (child instanceof TableRow row) {
            row.setColumnsWidthConstraints(mMaxWidths);
        }
        super.measureChildBeforeLayout(child, childIndex, widthMeasureSpec,
                totalWidth, heightMeasureSpec, totalHeight);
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

    /**
     * AOSP TableLayout.LayoutParams: rows are always MATCH_PARENT wide and,
     * unless a height is specified, WRAP_CONTENT high.
     */
    public static class LayoutParams extends LinearLayout.LayoutParams {
        public LayoutParams(Context c, AttributeSet attrs) {
            super(c, attrs);
        }

        public LayoutParams(int w, int h) {
            super(MATCH_PARENT, h);
        }

        public LayoutParams(int w, int h, float initWeight) {
            super(MATCH_PARENT, h, initWeight);
        }

        public LayoutParams() {
            super(MATCH_PARENT, WRAP_CONTENT);
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
            width = MATCH_PARENT;
        }

        public LayoutParams(ViewGroup.MarginLayoutParams source) {
            super(source);
            width = MATCH_PARENT;
        }

        /** AOSP: only the height is optional for a row. */
        @Override
        protected void setBaseAttributes(TypedArray a, int widthAttr,
                int heightAttr) {
            width = MATCH_PARENT;
            height = a.hasValue(heightAttr)
                    ? a.getLayoutDimension(heightAttr, "layout_height")
                    : WRAP_CONTENT;
        }
    }
}
