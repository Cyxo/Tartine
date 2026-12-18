package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.ContextMenu;
import android.view.View;
import android.view.ViewGroup;

/**
 * Tartine: the adapter-backed container contract, mirroring AOSP
 * {@code android.widget.AdapterView}. Selection and click listeners live
 * here; subclasses own layout and rows.
 */
public abstract class AdapterView<T extends Adapter> extends ViewGroup {

    public static final int INVALID_POSITION = -1;
    public static final long INVALID_ROW_ID = Long.MIN_VALUE;
    public static final int ITEM_VIEW_TYPE_HEADER_OR_FOOTER = -2;
    public static final int ITEM_VIEW_TYPE_IGNORE = -1;

    protected T mAdapter;
    private OnItemClickListener mOnItemClickListener;
    private OnItemSelectedListener mOnItemSelectedListener;
    private View mEmptyView;
    private int mSelectedPosition = INVALID_POSITION;
    private long mSelectedRowId = INVALID_ROW_ID;

    public AdapterView(Context context) {
        this(context, null);
    }

    public AdapterView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AdapterView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public int getCount() {
        return mAdapter == null ? 0 : mAdapter.getCount();
    }

    public Object getItemAtPosition(int position) {
        return mAdapter == null ? null : mAdapter.getItem(position);
    }

    public long getItemIdAtPosition(int position) {
        return mAdapter == null ? INVALID_ROW_ID : mAdapter.getItemId(position);
    }

    public int getPositionForView(View view) {
        View child = view;
        while (child != null) {
            if (child.getParent() == this) {
                return indexOfChild(child);
            }
            if (!(child.getParent() instanceof View)) {
                break;
            }
            child = (View) child.getParent();
        }
        return INVALID_POSITION;
    }

    public int getSelectedItemPosition() {
        return mSelectedPosition;
    }

    public long getSelectedItemId() {
        return mSelectedRowId;
    }

    public Object getSelectedItem() {
        return mAdapter != null && mSelectedPosition >= 0
                ? mAdapter.getItem(mSelectedPosition) : null;
    }

    public void setSelection(int position) {
        mSelectedPosition = position;
    }

    public void setEmptyView(View emptyView) {
        mEmptyView = emptyView;
        final T adapter = mAdapter;
        final boolean empty = adapter == null || adapter.isEmpty();
        updateEmptyStatus(empty);
    }

    /** AOSP AdapterView.updateEmptyStatus: swap the list for its empty view. */
    void updateEmptyStatus(boolean empty) {
        if (isInFilterMode()) {
            empty = false;
        }
        if (empty) {
            if (mEmptyView != null) {
                mEmptyView.setVisibility(View.VISIBLE);
                setVisibility(View.GONE);
            } else {
                setVisibility(View.VISIBLE);
            }
        } else {
            if (mEmptyView != null) {
                mEmptyView.setVisibility(View.GONE);
            }
            setVisibility(View.VISIBLE);
        }
    }

    /** AOSP AdapterView.isInFilterMode: the shell has no filter UI. */
    boolean isInFilterMode() {
        return false;
    }

    public View getEmptyView() {
        return mEmptyView;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        mOnItemClickListener = listener;
    }

    public OnItemClickListener getOnItemClickListener() {
        return mOnItemClickListener;
    }

    public void setOnItemSelectedListener(OnItemSelectedListener listener) {
        mOnItemSelectedListener = listener;
    }

    public OnItemSelectedListener getOnItemSelectedListener() {
        return mOnItemSelectedListener;
    }

    protected void performItemClick(View view, int position, long id) {
        if (mOnItemClickListener != null) {
            mOnItemClickListener.onItemClick(this, view, position, id);
        }
    }

    protected void performItemSelected(View view, int position, long id) {
        mSelectedPosition = position;
        mSelectedRowId = id;
        if (mOnItemSelectedListener != null) {
            mOnItemSelectedListener.onItemSelected(this, view, position, id);
        }
    }

    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
    }

    public interface OnItemClickListener {
        void onItemClick(AdapterView<?> parent, View view, int position, long id);
    }

    public interface OnItemSelectedListener {
        void onItemSelected(AdapterView<?> parent, View view, int position,
                long id);

        void onNothingSelected(AdapterView<?> parent);
    }

    public interface OnItemLongClickListener {
        boolean onItemLongClick(AdapterView<?> parent, View view, int position,
                long id);
    }

    /** AOSP AdapterContextMenuInfo: the row behind a context menu. */
    public static class AdapterContextMenuInfo
            implements ContextMenu.ContextMenuInfo {
        public long id;
        public int position;
        public View targetView;

        public AdapterContextMenuInfo(View targetView, int position, long id) {
            this.targetView = targetView;
            this.position = position;
            this.id = id;
        }
    }
}
