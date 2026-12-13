package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/**
 * Tartine: single-choice spinner, mirroring AOSP's adapter-backed selection
 * surface. The desktop shell shows the selected row inline; tapping opens the
 * adapter's drop-down view in a dialog overlay.
 */
public class Spinner extends AdapterView<SpinnerAdapter> {

    private SpinnerAdapter mAdapter;
    private int mSelectedPosition;
    private CharSequence mPrompt;
    private View mSelectedView;

    public Spinner(Context context) {
        this(context, null);
    }

    public Spinner(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public Spinner(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public Spinner(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr);
        setClickable(true);
    }

    public void setAdapter(SpinnerAdapter adapter) {
        mAdapter = adapter;
        rebuildSelected();
    }

    public SpinnerAdapter getAdapter() {
        return mAdapter;
    }

    public void setPrompt(CharSequence prompt) {
        mPrompt = prompt;
    }

    public CharSequence getPrompt() {
        return mPrompt;
    }

    public void setSelection(int position) {
        if (mAdapter == null || position < 0
                || position >= mAdapter.getCount()) {
            return;
        }
        mSelectedPosition = position;
        rebuildSelected();
    }

    public void setSelection(int position, boolean animate) {
        setSelection(position);
    }

    @Override
    public int getSelectedItemPosition() {
        return mSelectedPosition;
    }

    @Override
    public Object getSelectedItem() {
        return mAdapter == null ? null
                : mAdapter.getItem(mSelectedPosition);
    }

    public int getBaseline() {
        return -1;
    }

    private void rebuildSelected() {
        removeAllViews();
        mSelectedView = null;
        if (mAdapter == null || mAdapter.getCount() == 0) {
            requestLayout();
            return;
        }
        if (mSelectedPosition >= mAdapter.getCount()) {
            mSelectedPosition = 0;
        }
        mSelectedView = mAdapter.getView(mSelectedPosition, null, this);
        addView(mSelectedView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        requestLayout();
    }

    @Override
    public boolean performClick() {
        if (mAdapter == null || mAdapter.getCount() == 0) {
            return false;
        }
        int next = (mSelectedPosition + 1) % mAdapter.getCount();
        setSelection(next);
        return super.performClick();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            measureChild(child, widthMeasureSpec, heightMeasureSpec);
            height += child.getMeasuredHeight();
        }
        setMeasuredDimension(width, MeasureSpec.getMode(heightMeasureSpec)
                == MeasureSpec.UNSPECIFIED ? height
                : Math.max(height, MeasureSpec.getSize(heightMeasureSpec)));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right,
            int bottom) {
        int y = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.layout(0, y, right - left, y + child.getMeasuredHeight());
            y += child.getMeasuredHeight();
        }
    }
}
