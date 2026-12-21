package android.widget;

import android.content.Context;
import android.database.DataSetObserver;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

/**
 * Tartine: shared row layout, scrolling and click handling for list views.
 * AOSP's AbsListView sits between AdapterView and ListView; the shell keeps
 * the same split so ExpandableListView can reuse the row machinery.
 */
public abstract class AbsListView<T extends Adapter> extends AdapterView<T> {

    private static final int TOUCH_SLOP = 8;

    private DataSetObserver mObserver;
    private Drawable mDivider;
    private int mDividerHeight = 1;
    private int mScrollY;
    private int mMaxScrollY;
    private float mDownY;
    private float mLastY;
    private boolean mDragging;
    private boolean mClickCandidate;
    private int mDownPosition = -1;
    private boolean mLongPressFired;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mLongPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (mDownPosition >= 0 && !mDragging) {
                mLongPressFired = true;
                onRowLongClick(mDownPosition);
            }
        }
    };

    public AbsListView(Context context) {
        this(context, null);
    }

    public AbsListView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AbsListView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    protected abstract int getRowCount();

    protected abstract View getRowView(int position);

    protected abstract void onRowClick(int position, View row);

    protected void onRowLongClick(int position) {
        View row = getChildAt(position);
        if (row == null) {
            return;
        }
        setContextMenuInfo(new AdapterView.AdapterContextMenuInfo(row,
                position, getItemIdAtPosition(position)));
        showContextMenu();
    }

    public void setAdapter(T adapter) {
        if (mObserver != null && mAdapter != null) {
            mAdapter.unregisterDataSetObserver(mObserver);
        }
        mAdapter = adapter;
        if (mAdapter != null) {
            if (mObserver == null) {
                mObserver = new DataSetObserver() {
                    @Override
                    public void onChanged() {
                        rebuildRows();
                    }

                    @Override
                    public void onInvalidated() {
                        rebuildRows();
                    }
                };
            }
            mAdapter.registerDataSetObserver(mObserver);
        }
        rebuildRows();
    }

    /** Shared ListView/ExpandableListView divider setters. */
    protected final void setRowDivider(Drawable divider) {
        mDivider = divider;
        requestLayout();
        invalidate();
    }

    protected final void setRowDividerHeight(int height) {
        mDividerHeight = height;
        requestLayout();
        invalidate();
    }

    protected final Drawable getRowDivider() {
        return mDivider;
    }

    protected final int getRowDividerHeight() {
        if (mDivider == null) {
            return 0;
        }
        return mDividerHeight > 0 ? mDividerHeight
                : Math.max(0, mDivider.getIntrinsicHeight());
    }

    protected void rebuildRows() {
        removeAllViews();
        int count = mAdapter == null ? 0 : getRowCount();
        for (int i = 0; i < count; i++) {
            addView(getRowView(i));
        }
        if (getEmptyView() != null) {
            updateEmptyStatus(count == 0);
        }
        mScrollY = 0;
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);
        int width = widthMode == MeasureSpec.UNSPECIFIED
                ? Math.max(getSuggestedMinimumWidth(), 320) : widthSize;
        int totalHeight = 0;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            measureChildWithMargins(child,
                    MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                    0, MeasureSpec.makeMeasureSpec(0,
                            MeasureSpec.UNSPECIFIED), 0);
            totalHeight += child.getMeasuredHeight() + verticalMargins(child);
            if (i + 1 < count) {
                totalHeight += getRowDividerHeight();
            }
        }
        int measuredHeight = heightMode == MeasureSpec.EXACTLY
                ? heightSize : Math.min(totalHeight, heightSize);
        setMeasuredDimension(width, measuredHeight);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right,
            int bottom) {
        int width = right - left;
        int y = 0;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            int childHeight = child.getMeasuredHeight();
            child.layout(0, y - mScrollY, width,
                    y - mScrollY + childHeight);
            y += childHeight + verticalMargins(child);
            if (i + 1 < count) {
                y += getRowDividerHeight();
            }
        }
        mMaxScrollY = Math.max(0, y - (bottom - top));
        if (mScrollY > mMaxScrollY) {
            mScrollY = mMaxScrollY;
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        Drawable divider = getRowDivider();
        int height = getRowDividerHeight();
        if (divider == null || height <= 0) {
            return;
        }
        for (int i = 0; i + 1 < getChildCount(); i++) {
            View child = getChildAt(i);
            int top = child.getBottom();
            divider.setBounds(getPaddingLeft(), top,
                    getWidth() - getPaddingRight(), top + height);
            divider.draw(canvas);
        }
    }

    public void scrollTo(int x, int y) {
        int clamped = Math.max(0, Math.min(y, mMaxScrollY));
        if (clamped != mScrollY) {
            mScrollY = clamped;
            requestLayout();
            invalidate();
        }
    }

    public void scrollBy(int x, int y) {
        scrollTo(0, mScrollY + y);
    }

    public int getFirstVisiblePosition() {
        return 0;
    }

    public int getLastVisiblePosition() {
        return Math.max(0, getChildCount() - 1);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mDownY = event.getY();
                mLastY = mDownY;
                mDragging = false;
                mClickCandidate = true;
                mLongPressFired = false;
                mDownPosition = positionForY((int) mDownY);
                mHandler.removeCallbacks(mLongPressRunnable);
                if (mDownPosition >= 0) {
                    mHandler.postDelayed(mLongPressRunnable,
                            ViewConfiguration.getLongPressTimeout());
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                float delta = mLastY - event.getY();
                if (Math.abs(event.getY() - mDownY) > TOUCH_SLOP) {
                    mDragging = true;
                    mClickCandidate = false;
                    mHandler.removeCallbacks(mLongPressRunnable);
                }
                mLastY = event.getY();
                if (mDragging) {
                    scrollBy(0, (int) delta);
                }
                return true;
            case MotionEvent.ACTION_UP:
                mHandler.removeCallbacks(mLongPressRunnable);
                if (mLongPressFired) {
                    mLongPressFired = false;
                    mDragging = false;
                    mClickCandidate = false;
                    return true;
                }
                if (mClickCandidate) {
                    int position = positionForY((int) event.getY());
                    if (position >= 0 && position < getChildCount()) {
                        onRowClick(position, getChildAt(position));
                    }
                }
                mDragging = false;
                mClickCandidate = false;
                mDownPosition = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                mHandler.removeCallbacks(mLongPressRunnable);
                mDragging = false;
                mClickCandidate = false;
                mDownPosition = -1;
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL) {
            float delta = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (delta != 0) {
                scrollBy(0, (int) (-delta * 48));
                return true;
            }
        }
        return super.onGenericMotionEvent(event);
    }

    private static int verticalMargins(View child) {
        ViewGroup.LayoutParams params = child.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams margins =
                    (ViewGroup.MarginLayoutParams) params;
            return margins.topMargin + margins.bottomMargin;
        }
        return 0;
    }

    private int positionForY(int y) {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (y >= child.getTop() && y < child.getBottom()) {
                return i;
            }
        }
        return -1;
    }
}
