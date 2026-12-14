package android.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.StateSet;
import android.view.View;

/**
 * Tartine: expandable list view, mirroring AOSP
 * {@code android.widget.ExpandableListView}. Groups and their expanded
 * children flatten into the same row layout the base list view uses.
 */
public class ExpandableListView extends AbsListView<ExpandableListAdapter> {

    private static final int ATTR_EXPANDABLE_LIST_VIEW_STYLE = 0x0101006f;
    private static final int ATTR_GROUP_INDICATOR = 0x0101010b;
    private static final int ATTR_CHILD_DIVIDER = 0x01010111;
    private static final int ATTR_DIVIDER = 0x01010129;
    private static final int ATTR_DIVIDER_HEIGHT = 0x0101012a;
    private static final int STATE_EXPANDED = StateSet.STATE_EXPANDED;

    private boolean[] mExpanded = new boolean[0];
    private Drawable mGroupIndicator;
    private OnChildClickListener mOnChildClickListener;
    private OnGroupClickListener mOnGroupClickListener;
    private OnGroupCollapseListener mOnGroupCollapseListener;
    private OnGroupExpandListener mOnGroupExpandListener;

    public ExpandableListView(Context context) {
        this(context, null);
    }

    public ExpandableListView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ExpandableListView(Context context, AttributeSet attrs,
            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        int style = defStyleAttr != 0 ? defStyleAttr
                : ATTR_EXPANDABLE_LIST_VIEW_STYLE;
        TypedArray a = context.obtainStyledAttributes(attrs,
                new int[] {ATTR_GROUP_INDICATOR, ATTR_CHILD_DIVIDER,
                        ATTR_DIVIDER, ATTR_DIVIDER_HEIGHT}, style, 0);
        try {
            setGroupIndicator(a.getDrawable(0));
            Drawable divider = a.getDrawable(1);
            if (divider == null) {
                divider = a.getDrawable(2);
            }
            setChildDivider(divider);
            setDividerHeight(a.getDimensionPixelSize(3, 0));
        } finally {
            a.recycle();
        }
    }

    public void setAdapter(ExpandableListAdapter adapter) {
        mExpanded = new boolean[adapter == null ? 0 : adapter.getGroupCount()];
        super.setAdapter(adapter);
    }

    public ExpandableListAdapter getExpandableListAdapter() {
        return mAdapter;
    }

    @Override
    protected int getRowCount() {
        if (mAdapter == null) {
            return 0;
        }
        int count = 0;
        for (int group = 0; group < mAdapter.getGroupCount(); group++) {
            count++;
            if (isGroupExpanded(group)) {
                count += mAdapter.getChildrenCount(group);
            }
        }
        return count;
    }

    @Override
    protected View getRowView(int position) {
        int row = 0;
        for (int group = 0; group < mAdapter.getGroupCount(); group++) {
            if (row == position) {
                return mAdapter.getGroupView(group, isGroupExpanded(group),
                        null, this);
            }
            row++;
            if (isGroupExpanded(group)) {
                int children = mAdapter.getChildrenCount(group);
                for (int child = 0; child < children; child++) {
                    if (row == position) {
                        return mAdapter.getChildView(group, child,
                                child == children - 1, null, this);
                    }
                    row++;
                }
            }
        }
        return new View(getContext());
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        Drawable indicator = mGroupIndicator;
        if (indicator == null) {
            return;
        }
        int width = indicator.getIntrinsicWidth();
        int height = indicator.getIntrinsicHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        for (int row = 0; row < getChildCount(); row++) {
            int group = groupForRow(row);
            if (group < 0) {
                continue;
            }
            View child = getChildAt(row);
            indicator.setState(isGroupExpanded(group)
                    ? new int[] {STATE_EXPANDED} : StateSet.WILD_CARD);
            int top = child.getTop() + (child.getHeight() - height) / 2;
            indicator.setBounds(getPaddingLeft(), top,
                    getPaddingLeft() + width, top + height);
            indicator.draw(canvas);
        }
    }

    /** Group index for a group-header row, or -1 for a child row. */
    private int groupForRow(int position) {
        int row = 0;
        for (int group = 0; group < mAdapter.getGroupCount(); group++) {
            if (row == position) {
                return group;
            }
            row++;
            if (isGroupExpanded(group)) {
                row += mAdapter.getChildrenCount(group);
            }
        }
        return -1;
    }

    @Override
    protected void onRowClick(int position, View row) {
        int rowIndex = 0;
        for (int group = 0; group < mAdapter.getGroupCount(); group++) {
            if (rowIndex == position) {
                if (mOnGroupClickListener != null
                        && mOnGroupClickListener.onGroupClick(
                                this, row, group,
                                mAdapter.getGroupId(group))) {
                    return;
                }
                if (isGroupExpanded(group)) {
                    collapseGroup(group);
                } else {
                    expandGroup(group);
                }
                return;
            }
            rowIndex++;
            if (isGroupExpanded(group)) {
                int children = mAdapter.getChildrenCount(group);
                for (int child = 0; child < children; child++) {
                    if (rowIndex == position) {
                        long id = mAdapter.getChildId(group, child);
                        if (mAdapter.isChildSelectable(group, child)
                                && mOnChildClickListener != null) {
                            mOnChildClickListener.onChildClick(this, row,
                                    group, child, id);
                        }
                        return;
                    }
                    rowIndex++;
                }
            }
        }
    }

    public boolean expandGroup(int groupPosition) {
        if (groupPosition < 0 || mAdapter == null
                || groupPosition >= mAdapter.getGroupCount()) {
            return false;
        }
        ensureExpandedSize();
        if (mExpanded[groupPosition]) {
            return false;
        }
        mExpanded[groupPosition] = true;
        rebuildRows();
        if (mOnGroupExpandListener != null) {
            mOnGroupExpandListener.onGroupExpand(groupPosition);
        }
        return true;
    }

    public boolean collapseGroup(int groupPosition) {
        if (groupPosition < 0 || mAdapter == null
                || groupPosition >= mAdapter.getGroupCount()) {
            return false;
        }
        ensureExpandedSize();
        if (!mExpanded[groupPosition]) {
            return false;
        }
        mExpanded[groupPosition] = false;
        rebuildRows();
        if (mOnGroupCollapseListener != null) {
            mOnGroupCollapseListener.onGroupCollapse(groupPosition);
        }
        return true;
    }

    public boolean isGroupExpanded(int groupPosition) {
        return groupPosition >= 0 && groupPosition < mExpanded.length
                && mExpanded[groupPosition];
    }

    private void ensureExpandedSize() {
        int groups = mAdapter.getGroupCount();
        if (mExpanded.length == groups) {
            return;
        }
        boolean[] expanded = new boolean[groups];
        System.arraycopy(mExpanded, 0, expanded, 0,
                Math.min(mExpanded.length, groups));
        mExpanded = expanded;
    }

    public void setOnChildClickListener(OnChildClickListener listener) {
        mOnChildClickListener = listener;
    }

    public void setOnGroupClickListener(OnGroupClickListener listener) {
        mOnGroupClickListener = listener;
    }

    public void setOnGroupCollapseListener(OnGroupCollapseListener listener) {
        mOnGroupCollapseListener = listener;
    }

    public void setOnGroupExpandListener(OnGroupExpandListener listener) {
        mOnGroupExpandListener = listener;
    }

    public void setCacheColorHint(int color) {
    }

    public void setGroupIndicator(Drawable indicator) {
        mGroupIndicator = indicator;
        invalidate();
    }

    public Drawable getGroupIndicator() {
        return mGroupIndicator;
    }

    public void setChildIndicator(Drawable indicator) {
    }

    public void setChildDivider(Drawable divider) {
        setRowDivider(divider);
    }

    public void setDivider(Drawable divider) {
        setRowDivider(divider);
    }

    public Drawable getDivider() {
        return getRowDivider();
    }

    public void setDividerHeight(int height) {
        setRowDividerHeight(height);
    }

    public int getDividerHeight() {
        return getRowDividerHeight();
    }

    public interface OnChildClickListener {
        boolean onChildClick(ExpandableListView parent, View v,
                int groupPosition, int childPosition, long id);
    }

    public interface OnGroupClickListener {
        boolean onGroupClick(ExpandableListView parent, View v,
                int groupPosition, long id);
    }

    public interface OnGroupCollapseListener {
        void onGroupCollapse(int groupPosition);
    }

    public interface OnGroupExpandListener {
        void onGroupExpand(int groupPosition);
    }
}
