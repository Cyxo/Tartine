package android.widget;

import android.database.DataSetObserver;
import android.view.View;
import android.view.ViewGroup;

/**
 * Tartine: the adapter contract expandable list views consume, mirroring
 * AOSP {@code android.widget.ExpandableListAdapter}.
 */
public interface ExpandableListAdapter extends Adapter {

    int getGroupCount();

    int getChildrenCount(int groupPosition);

    Object getGroup(int groupPosition);

    Object getChild(int groupPosition, int childPosition);

    long getGroupId(int groupPosition);

    long getChildId(int groupPosition, int childPosition);

    boolean hasStableIds();

    View getGroupView(int groupPosition, boolean isExpanded,
            View convertView, ViewGroup parent);

    View getChildView(int groupPosition, int childPosition,
            boolean isLastChild, View convertView, ViewGroup parent);

    boolean isChildSelectable(int groupPosition, int childPosition);

    boolean areAllItemsEnabled();

    boolean isEmpty();

    void registerDataSetObserver(DataSetObserver observer);

    void unregisterDataSetObserver(DataSetObserver observer);

    void notifyDataSetChanged();

    void notifyDataSetInvalidated();

    @Override
    default int getCount() {
        int count = 0;
        for (int group = 0; group < getGroupCount(); group++) {
            count += getChildrenCount(group) + 1;
        }
        return count;
    }

    @Override
    default Object getItem(int position) {
        return null;
    }

    @Override
    default long getItemId(int position) {
        return position;
    }

    @Override
    default int getItemViewType(int position) {
        return 0;
    }

    @Override
    default View getView(int position, View convertView, ViewGroup parent) {
        return null;
    }

    @Override
    default int getViewTypeCount() {
        return 1;
    }
}
