package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

/**
 * Tartine: expandable list view, mirroring AOSP
 * {@code android.widget.ExpandableListView}. Groups and their expanded
 * children flatten into the same row layout the base list view uses.
 */
public class ExpandableListView extends AbsListView<ExpandableListAdapter> {

    private boolean[] mExpanded = new boolean[0];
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

    public void setGroupIndicator(android.graphics.drawable.Drawable indicator) {
    }

    public void setChildIndicator(android.graphics.drawable.Drawable indicator) {
    }

    public void setChildDivider(android.graphics.drawable.Drawable divider) {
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
