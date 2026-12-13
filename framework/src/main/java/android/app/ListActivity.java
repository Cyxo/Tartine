package android.app;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListAdapter;
import android.widget.ListView;

/**
 * Tartine: the legacy list activity shell, mirroring AOSP
 * {@code android.app.ListActivity}. The layout's {@code android.R.id.list}
 * view becomes the managed list and item clicks route to
 * {@link #onListItemClick}.
 */
public class ListActivity extends Activity
        implements AdapterView.OnItemClickListener {

    /** android.R.id.list; app resources compile the same value. */
    private static final int LIST_ID = 0x0102000a;
    /** android.R.id.empty. */
    private static final int EMPTY_ID = 0x01020004;

    protected ListAdapter mAdapter;
    protected ListView mList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mList = new ListView(this);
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
                    "Your content must have a ListView whose id attribute is"
                    + " 'android.R.id.list'");
        }
        mList.setOnItemClickListener(this);
        if (empty != null) {
            mList.setEmptyView(empty);
        }
    }

    public void setListAdapter(ListAdapter adapter) {
        mAdapter = adapter;
        mList.setAdapter(adapter);
    }

    public ListAdapter getListAdapter() {
        return mAdapter;
    }

    public ListView getListView() {
        return mList;
    }

    public long getSelectedItemId() {
        return mList.getSelectedItemId();
    }

    public int getSelectedItemPosition() {
        return mList.getSelectedItemPosition();
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position,
            long id) {
        onListItemClick(mList, view, position, id);
    }

    protected void onListItemClick(ListView l, View v, int position, long id) {
    }
}
