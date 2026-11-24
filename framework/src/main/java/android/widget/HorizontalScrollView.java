package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;

/**
 * AOSP {@code android.widget.HorizontalScrollView}: a {@link FrameLayout}
 * holding one child wider than the viewport, with clamped horizontal
 * scrolling, touch-drag/fling gestures, mouse-wheel scrolling and the
 * {@code fillViewport} option.
 *
 * <p>Gesture deviations from the AOSP body, all one visual subsystem: no
 * {@code EdgeEffect} overscroll glow and no overscroll distance, so
 * {@code scrollTo} clamps at the content range instead of stretching past
 * it, and no multi-pointer tracking (the desktop mouse is one pointer).
 */
public class HorizontalScrollView extends FrameLayout {

    private static final int ATTR_FILL_VIEWPORT = 0x0101017A;

    /** AOSP HorizontalScrollView.INVALID_POINTER. */
    private static final int INVALID_POINTER = -1;

    private OverScroller mScroller;
    private int mTouchSlop;
    private int mMinimumVelocity;
    private int mMaximumVelocity;
    private float mHorizontalScrollFactor;

    private VelocityTracker mVelocityTracker;
    private boolean mIsBeingDragged;
    private int mLastMotionX;
    private int mActivePointerId = INVALID_POINTER;

    private boolean mFillViewport;

    public HorizontalScrollView(Context context) {
        this(context, null);
    }

    public HorizontalScrollView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public HorizontalScrollView(Context context, AttributeSet attrs,
            int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public HorizontalScrollView(Context context, AttributeSet attrs,
            int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr);
        android.content.res.TypedArray a = context.obtainStyledAttributes(
                attrs, new int[] {ATTR_FILL_VIEWPORT}, defStyleAttr,
                defStyleRes);
        try {
            mFillViewport = a.getBoolean(0, false);
        } finally {
            a.recycle();
        }
        initScrollView();
    }

    /** AOSP HorizontalScrollView.initScrollView: gesture state + constants. */
    private void initScrollView() {
        mScroller = new OverScroller(getContext());
        final ViewConfiguration configuration = ViewConfiguration.get(
                getContext());
        mTouchSlop = configuration.getScaledTouchSlop();
        mMinimumVelocity = configuration.getScaledMinimumFlingVelocity();
        mMaximumVelocity = configuration.getScaledMaximumFlingVelocity();
        mHorizontalScrollFactor = configuration.getScaledHorizontalScrollFactor();
    }

    /** Sets whether a narrow child is stretched to the viewport width. */
    public void setFillViewport(boolean fillViewport) {
        if (mFillViewport != fillViewport) {
            mFillViewport = fillViewport;
            requestLayout();
        }
    }

    /** Returns whether a narrow child is stretched to the viewport width. */
    public boolean isFillViewport() {
        return mFillViewport;
    }

    @Override
    protected void measureChild(View child, int parentWidthMeasureSpec,
            int parentHeightMeasureSpec) {
        ViewGroup.LayoutParams lp = child.getLayoutParams();
        int childWidthMeasureSpec = MeasureSpec.makeMeasureSpec(0,
                MeasureSpec.MODE_UNSPECIFIED);
        int childHeightMeasureSpec = getChildMeasureSpec(
                parentHeightMeasureSpec, getPaddingTop() + getPaddingBottom(),
                lp.height);
        child.measure(childWidthMeasureSpec, childHeightMeasureSpec);
    }

    @Override
    protected void measureChildWithMargins(View child,
            int parentWidthMeasureSpec, int widthUsed,
            int parentHeightMeasureSpec, int heightUsed) {
        MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
        int childWidthMeasureSpec = MeasureSpec.makeMeasureSpec(
                lp.leftMargin + lp.rightMargin, MeasureSpec.MODE_UNSPECIFIED);
        int childHeightMeasureSpec = getChildMeasureSpec(
                parentHeightMeasureSpec,
                getPaddingTop() + getPaddingBottom() + lp.topMargin
                        + lp.bottomMargin + heightUsed, lp.height);
        child.measure(childWidthMeasureSpec, childHeightMeasureSpec);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (!mFillViewport) {
            return;
        }
        final int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        if (widthMode == MeasureSpec.MODE_UNSPECIFIED) {
            return;
        }
        if (getChildCount() > 0) {
            final View child = getChildAt(0);
            final int width = getMeasuredWidth();
            if (child.getMeasuredWidth() < width) {
                ViewGroup.LayoutParams lp = child.getLayoutParams();
                int childHeightMeasureSpec = getChildMeasureSpec(
                        heightMeasureSpec,
                        getPaddingTop() + getPaddingBottom(), lp.height);
                child.measure(MeasureSpec.makeMeasureSpec(
                        width - getPaddingLeft() - getPaddingRight(),
                        MeasureSpec.MODE_EXACTLY), childHeightMeasureSpec);
            }
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (getChildCount() > 0) {
            View child = getChildAt(0);
            int childWidth = child.getMeasuredWidth();
            int childHeight = child.getMeasuredHeight();
            int left = getPaddingLeft();
            int top = getPaddingTop();
            child.layout(left, top, left + childWidth, top + childHeight);
        }
    }

    @Override
    public void scrollTo(int x, int y) {
        int maxX = getScrollRange();
        int clamped = Math.max(0, Math.min(x, maxX));
        if (clamped != x) {
            x = clamped;
        }
        super.scrollTo(x, y);
    }

    /** The horizontal scroll range of the content child. */
    public int getScrollRange() {
        if (getChildCount() == 0) {
            return 0;
        }
        View child = getChildAt(0);
        return Math.max(0, child.getWidth() + getPaddingLeft()
                + getPaddingRight() - getWidth());
    }

    /** Scrolls by a delta, clamped to the content range. */
    public void scrollBy(int x, int y) {
        scrollTo(getScrollX() + x, getScrollY() + y);
    }

    /** Scrolls to the start or end of the content. */
    public final void fullScroll(int direction) {
        scrollTo(direction > 0 ? getScrollRange() : 0, getScrollY());
    }

    /** Scrolls one viewport in {@code direction}. */
    public boolean pageScroll(int direction) {
        int amount = Math.max(1, getWidth() - getPaddingLeft()
                - getPaddingRight());
        scrollBy(direction > 0 ? amount : -amount, 0);
        return true;
    }

    /** Scrolls by a small step in {@code direction}. */
    public boolean arrowScroll(int direction) {
        int amount = Math.max(1, getWidth() / 8);
        scrollBy(direction > 0 ? amount : -amount, 0);
        return true;
    }

    /** Animated scrolling is a direct jump in the staging shell. */
    public final void smoothScrollTo(int x, int y) {
        scrollTo(x, y);
    }

    /** Animated scrolling is a direct jump in the staging shell. */
    public final void smoothScrollBy(int dx, int dy) {
        scrollBy(dx, dy);
    }

    /**
     * AOSP HorizontalScrollView.onInterceptTouchEvent: claim the gesture once
     * the pointer has travelled further than the touch slop, so a drag over a
     * clickable child scrolls instead of clicking. Omitted legs: the
     * in-child hit test on DOWN (padding drags scroll too), the edge-glow
     * catch and the multi-pointer cases.
     */
    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        final int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE && mIsBeingDragged) {
            return true;
        }
        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                mLastMotionX = (int) ev.getX();
                mActivePointerId = ev.getPointerId(0);
                initOrResetVelocityTracker();
                mVelocityTracker.addMovement(ev);
                // Touching during a fling catches the scroll immediately.
                mIsBeingDragged = !mScroller.isFinished();
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                if (mActivePointerId == INVALID_POINTER) {
                    break;
                }
                final int x = (int) ev.getX();
                if (Math.abs(x - mLastMotionX) > mTouchSlop) {
                    mIsBeingDragged = true;
                    mLastMotionX = x;
                    initVelocityTrackerIfNotExists();
                    mVelocityTracker.addMovement(ev);
                    final ViewParent parent = getParent();
                    if (parent != null) {
                        parent.requestDisallowInterceptTouchEvent(true);
                    }
                }
                break;
            }
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_UP:
                mIsBeingDragged = false;
                mActivePointerId = INVALID_POINTER;
                break;
            default:
                break;
        }
        return mIsBeingDragged;
    }

    /**
     * AOSP HorizontalScrollView.onTouchEvent: follow the pointer once
     * dragging, then fling on release when the velocity clears the minimum.
     * The overScrollBy/EdgeEffect legs collapse into the clamped scrollTo.
     */
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        initVelocityTrackerIfNotExists();
        mVelocityTracker.addMovement(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                if (getChildCount() == 0) {
                    return false;
                }
                if (!mScroller.isFinished()) {
                    mScroller.abortAnimation();
                    final ViewParent parent = getParent();
                    if (parent != null) {
                        parent.requestDisallowInterceptTouchEvent(true);
                    }
                }
                mLastMotionX = (int) ev.getX();
                mActivePointerId = ev.getPointerId(0);
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                final int x = (int) ev.getX();
                int deltaX = mLastMotionX - x;
                if (!mIsBeingDragged && Math.abs(deltaX) > mTouchSlop) {
                    final ViewParent parent = getParent();
                    if (parent != null) {
                        parent.requestDisallowInterceptTouchEvent(true);
                    }
                    mIsBeingDragged = true;
                    // The slop is not scrolled: the content stays under the
                    // pointer at the moment the gesture becomes a drag.
                    if (deltaX > 0) {
                        deltaX -= mTouchSlop;
                    } else {
                        deltaX += mTouchSlop;
                    }
                }
                if (mIsBeingDragged) {
                    mLastMotionX = x;
                    scrollBy(deltaX, 0);
                }
                break;
            }
            case MotionEvent.ACTION_UP: {
                if (mIsBeingDragged) {
                    final VelocityTracker tracker = mVelocityTracker;
                    tracker.computeCurrentVelocity(1000, mMaximumVelocity);
                    final int initialVelocity =
                            (int) tracker.getXVelocity(mActivePointerId);
                    if (getChildCount() > 0
                            && Math.abs(initialVelocity) > mMinimumVelocity) {
                        fling(-initialVelocity);
                    }
                    endDrag();
                }
                break;
            }
            case MotionEvent.ACTION_CANCEL: {
                if (mIsBeingDragged) {
                    endDrag();
                }
                break;
            }
            default:
                break;
        }
        return true;
    }

    /** Ends the gesture without a springback (there is no overscroll). */
    private void endDrag() {
        mIsBeingDragged = false;
        mActivePointerId = INVALID_POINTER;
        recycleVelocityTracker();
    }

    private void initOrResetVelocityTracker() {
        if (mVelocityTracker == null) {
            mVelocityTracker = VelocityTracker.obtain();
        } else {
            mVelocityTracker.clear();
        }
    }

    private void initVelocityTrackerIfNotExists() {
        if (mVelocityTracker == null) {
            mVelocityTracker = VelocityTracker.obtain();
        }
    }

    private void recycleVelocityTracker() {
        if (mVelocityTracker != null) {
            mVelocityTracker.recycle();
            mVelocityTracker = null;
        }
    }

    /** AOSP HorizontalScrollView.fling: start the scroller's fling physics. */
    public void fling(int velocityX) {
        if (getChildCount() > 0) {
            int width = getWidth() - getPaddingRight() - getPaddingLeft();
            int right = getChildAt(0).getWidth();
            mScroller.fling(mScrollX, mScrollY, velocityX, 0,
                    0, Math.max(0, right - width), 0, 0, width / 2, 0);
            postInvalidateOnAnimation();
        }
    }

    /**
     * AOSP HorizontalScrollView.computeScroll: apply the scroller's position
     * and keep the frames coming until it finishes. View.draw calls this
     * before reading the scroll offsets.
     */
    @Override
    public void computeScroll() {
        if (mScroller.computeScrollOffset()) {
            final int x = mScroller.getCurrX();
            final int y = mScroller.getCurrY();
            if (mScrollX != x || mScrollY != y) {
                scrollTo(x, y);
            }
            if (!mScroller.isFinished()) {
                postInvalidateOnAnimation();
            }
        }
    }

    /**
     * AOSP HorizontalScrollView.onGenericMotionEvent: a horizontal wheel
     * (or shift + vertical wheel) scrolls by the scroll factor, clamped to
     * the content range. Mouse sources never overscroll.
     */
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL && !mIsBeingDragged) {
            final float axisValue;
            if (event.isFromSource(InputDevice.SOURCE_CLASS_POINTER)) {
                if ((event.getMetaState() & KeyEvent.META_SHIFT_ON) != 0) {
                    axisValue = -event.getAxisValue(MotionEvent.AXIS_VSCROLL);
                } else {
                    axisValue = event.getAxisValue(MotionEvent.AXIS_HSCROLL);
                }
            } else {
                axisValue = 0;
            }
            final int delta = Math.round(axisValue * mHorizontalScrollFactor);
            if (delta != 0) {
                final int oldScrollX = mScrollX;
                int newScrollX = oldScrollX + delta;
                newScrollX = Math.max(0, Math.min(newScrollX, getScrollRange()));
                if (newScrollX != oldScrollX) {
                    super.scrollTo(newScrollX, mScrollY);
                    return true;
                }
            }
        }
        return super.onGenericMotionEvent(event);
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return "android.widget.HorizontalScrollView";
    }
}
