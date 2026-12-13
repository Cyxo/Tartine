package android.widget;

import android.database.DataSetObservable;
import android.database.DataSetObserver;

/**
 * Tartine: base for expandable adapters, mirroring AOSP
 * {@code BaseExpandableListAdapter}. Subclasses supply the group/child
 * counts, ids and row views; this class owns notifications and the combined
 * id packing.
 */
public abstract class BaseExpandableListAdapter
        implements ExpandableListAdapter {

    private final DataSetObservable mDataSetObservable =
            new DataSetObservable();

    public void registerDataSetObserver(DataSetObserver observer) {
        mDataSetObservable.registerObserver(observer);
    }

    public void unregisterDataSetObserver(DataSetObserver observer) {
        mDataSetObservable.unregisterObserver(observer);
    }

    public void notifyDataSetChanged() {
        mDataSetObservable.notifyChanged();
    }

    public void notifyDataSetInvalidated() {
        mDataSetObservable.notifyInvalidated();
    }

    public boolean areAllItemsEnabled() {
        return true;
    }

    public boolean isEmpty() {
        return getGroupCount() == 0;
    }

    public long getCombinedChildId(long groupId, long childId) {
        return 0x8000000000000000L | ((groupId & 0x7FFFFFFFL) << 32)
                | (childId & 0xFFFFFFFFL);
    }

    public long getCombinedGroupId(long groupId) {
        return (groupId & 0x7FFFFFFFL) << 32;
    }
}
