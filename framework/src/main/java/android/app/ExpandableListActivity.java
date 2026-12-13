package android.app;

import android.os.Bundle;
import android.view.View;
import android.widget.ExpandableListAdapter;
import android.widget.ExpandableListView;

/**
 * Tartine: the legacy expandable-list activity shell, mirroring AOSP
 * {@code android.app.ExpandableListActivity}. The layout's
 * {@code android.R.id.list} view becomes the managed list.
 */
public class ExpandableListActivity extends Activity
        implements ExpandableListView.OnChildClickListener,
        ExpandableListView.OnGroupCollapseListener,
        ExpandableListView.OnGroupExpandListener {

    /** android.R.id.list; app resources compile the same value. */
    private static final int LIST_ID = 0x0102000a;
    /** android.R.id.empty. */
    private static final int EMPTY_ID = 0x01020004;

    ExpandableListAdapter mAdapter;
    ExpandableListView mList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mList = new ExpandableListView(this);
        mList.setId(LIST_ID);
        setContentView(mList);
    }

    @Override
    public void onContentChanged() {
        super.onContentChanged();
        View empty = findViewById(EMPTY_ID);
        mList = findViewById(LIST_ID);
        if (mList == null) {
            throw new RuntimeException(
                    "Your content must have an ExpandableListView whose id"
                    + " attribute is 'android.R.id.list'");
        }
        mList.setOnChildClickListener(this);
        mList.setOnGroupCollapseListener(this);
        mList.setOnGroupExpandListener(this);
        if (empty != null) {
            mList.setEmptyView(empty);
        }
    }

    public void setListAdapter(ExpandableListAdapter adapter) {
        mAdapter = adapter;
        mList.setAdapter(adapter);
    }

    public ExpandableListAdapter getExpandableListAdapter() {
        return mAdapter;
    }

    public ExpandableListView getExpandableListView() {
        return mList;
    }

    public long getSelectedId() {
        return mList.getSelectedItemId();
    }

    public long getSelectedPosition() {
        return mList.getSelectedItemPosition();
    }

    @Override
    public boolean onChildClick(ExpandableListView parent, View v,
            int groupPosition, int childPosition, long id) {
        return false;
    }

    @Override
    public void onGroupCollapse(int groupPosition) {
    }

    @Override
    public void onGroupExpand(int groupPosition) {
    }
}
