package android.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

/**
 * Tartine: vertical list view, mirroring AOSP {@code android.widget.ListView}
 * closely enough for Adapter-backed screens: rows are adapter views laid out
 * top to bottom, with click dispatch through {@link AdapterView}.
 */
public class ListView extends AbsListView<ListAdapter> {

    public ListView(Context context) {
        this(context, null);
    }

    public ListView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ListView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setAdapter(ListAdapter adapter) {
        super.setAdapter(adapter);
    }

    public ListAdapter getAdapter() {
        return mAdapter;
    }

    @Override
    protected int getRowCount() {
        return mAdapter == null ? 0 : mAdapter.getCount();
    }

    @Override
    protected View getRowView(int position) {
        return mAdapter.getView(position, null, this);
    }

    @Override
    protected void onRowClick(int position, View row) {
        long id = mAdapter.getItemId(position);
        performItemSelected(row, position, id);
        performItemClick(row, position, id);
    }

    public void smoothScrollToPosition(int position) {
        setSelection(position);
    }

    public void smoothScrollToPositionFromTop(int position, int offset) {
        setSelection(position);
    }

    public void setSelectionFromTop(int position, int y) {
        setSelection(position);
    }

    public void setEmptyView(View emptyView) {
        super.setEmptyView(emptyView);
    }

    public void setCacheColorHint(int color) {
    }

    public void setTextFilterEnabled(boolean enabled) {
    }

    public void setFastScrollEnabled(boolean enabled) {
    }

    public void setScrollingCacheEnabled(boolean enabled) {
    }

    public void setDrawSelectorOnTop(boolean onTop) {
    }

    public void setSelector(int selector) {
    }

    public void setSelector(Drawable selector) {
    }

    public void setDivider(Drawable divider) {
    }

    public void setDividerHeight(int height) {
    }

    public void setHeaderDividersEnabled(boolean enabled) {
    }

    public void setFooterDividersEnabled(boolean enabled) {
    }

    public void setStackFromBottom(boolean stackFromBottom) {
    }

    public void setTranscriptMode(int mode) {
    }

    public void setChoiceMode(int choiceMode) {
    }

    public int getChoiceMode() {
        return 0;
    }

    public int getCheckedItemPosition() {
        return INVALID_POSITION;
    }

    public void setItemChecked(int position, boolean value) {
    }
}
