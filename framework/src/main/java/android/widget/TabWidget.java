package android.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/**
 * AOSP {@code TabWidget} (android-14.0.0_r1
 * core/java/android/widget/TabWidget.java): the horizontal tab strip. Its
 * theme style ({@code tabWidgetStyle}) supplies the tab indicator layout,
 * divider and the classic bottom strips.
 */
public class TabWidget extends LinearLayout {

    /** android.R.attr.tabWidgetStyle. */
    private static final int ATTR_TAB_WIDGET_STYLE = 0x01010083;
    private static final int ATTR_TAB_STRIP_LEFT = 0x010102BB;
    private static final int ATTR_TAB_STRIP_RIGHT = 0x010102BC;
    private static final int ATTR_TAB_STRIP_ENABLED = 0x010102BD;
    /** android:attr/tabLayout, a private platform attribute. */
    private static final int ATTR_TAB_LAYOUT = 0x01120100;

    /** R.layout.tab_indicator_holo (android-14.0.0_r1). */
    private static final int LAYOUT_TAB_INDICATOR_HOLO = 0x0109015D;
    /** R.drawable.tab_bottom_left / tab_bottom_right. */
    private static final int DRAWABLE_TAB_BOTTOM_LEFT = 0x01080A34;
    private static final int DRAWABLE_TAB_BOTTOM_RIGHT = 0x01080A36;

    private final Rect mBounds = new Rect();
    private OnTabSelectionChanged mSelectionChangedListener;
    private int mSelectedTab = -1;
    private Drawable mLeftStrip;
    private Drawable mRightStrip;
    private boolean mDrawBottomStrips = true;
    private boolean mStripMoved;
    private int mTabLayoutId;

    public TabWidget(Context context) {
        this(context, null);
    }

    public TabWidget(Context context, AttributeSet attrs) {
        this(context, attrs, ATTR_TAB_WIDGET_STYLE);
    }

    public TabWidget(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public TabWidget(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs,
                new int[] {ATTR_TAB_STRIP_ENABLED, ATTR_TAB_STRIP_LEFT,
                        ATTR_TAB_STRIP_RIGHT, ATTR_TAB_LAYOUT},
                defStyleAttr, defStyleRes);
        try {
            mDrawBottomStrips = a.getBoolean(0, mDrawBottomStrips);
            Drawable left = a.getDrawable(1);
            mLeftStrip = left != null ? left
                    : context.getDrawable(DRAWABLE_TAB_BOTTOM_LEFT);
            Drawable right = a.getDrawable(2);
            mRightStrip = right != null ? right
                    : context.getDrawable(DRAWABLE_TAB_BOTTOM_RIGHT);
            int layoutId = a.getResourceId(3, 0);
            mTabLayoutId = layoutId != 0 ? layoutId
                    : LAYOUT_TAB_INDICATOR_HOLO;
        } finally {
            a.recycle();
        }
    }

    /** The theme's tab indicator layout resource (tab_indicator_holo). */
    int getTabLayoutId() {
        return mTabLayoutId;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        mStripMoved = true;
        super.onSizeChanged(w, h, oldw, oldh);
    }

    @Override
    protected int getChildDrawingOrder(int childCount, int i) {
        if (mSelectedTab == -1) {
            return i;
        }
        // Always draw the selected tab last, so its shadow/background sits on
        // top of its neighbours.
        if (i == childCount - 1) {
            return mSelectedTab;
        } else if (i >= mSelectedTab) {
            return i + 1;
        }
        return i;
    }

    void setOnTabSelectionChanged(OnTabSelectionChanged listener) {
        mSelectionChangedListener = listener;
    }

    public int getTabCount() {
        return getChildCount();
    }

    public View getChildTabViewAt(int index) {
        return getChildAt(index);
    }

    public void setCurrentTab(int index) {
        if (index < 0 || index >= getTabCount() || index == mSelectedTab) {
            return;
        }
        if (mSelectedTab != -1) {
            getChildTabViewAt(mSelectedTab).setSelected(false);
        }
        mSelectedTab = index;
        getChildTabViewAt(mSelectedTab).setSelected(true);
        mStripMoved = true;
    }

    public int getCurrentTab() {
        return mSelectedTab;
    }

    public void setDividerDrawable(Drawable drawable) {
        super.setDividerDrawable(drawable);
    }

    public void setLeftStripDrawable(Drawable drawable) {
        mLeftStrip = drawable;
        mStripMoved = true;
        invalidate();
    }

    public void setRightStripDrawable(Drawable drawable) {
        mRightStrip = drawable;
        mStripMoved = true;
        invalidate();
    }

    public void setStripEnabled(boolean enabled) {
        mDrawBottomStrips = enabled;
        invalidate();
    }

    public boolean isStripEnabled() {
        return mDrawBottomStrips;
    }

    @Override
    public void childDrawableStateChanged(View child) {
        if (getTabCount() > 0 && child == getChildTabViewAt(mSelectedTab)) {
            invalidate();
        }
        super.childDrawableStateChanged(child);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (getTabCount() == 0 || !mDrawBottomStrips) {
            return;
        }
        final View selectedChild = getChildTabViewAt(mSelectedTab);
        if (selectedChild == null) {
            return;
        }
        final Drawable leftStrip = mLeftStrip;
        final Drawable rightStrip = mRightStrip;
        if (leftStrip != null) {
            leftStrip.setState(selectedChild.getDrawableState());
        }
        if (rightStrip != null) {
            rightStrip.setState(selectedChild.getDrawableState());
        }
        if (mStripMoved) {
            final Rect bounds = mBounds;
            bounds.left = selectedChild.getLeft();
            bounds.right = selectedChild.getRight();
            final int myHeight = getHeight();
            if (leftStrip != null) {
                leftStrip.setBounds(
                        Math.min(0, bounds.left - leftStrip.getIntrinsicWidth()),
                        myHeight - leftStrip.getIntrinsicHeight(),
                        bounds.left, myHeight);
            }
            if (rightStrip != null) {
                rightStrip.setBounds(bounds.right,
                        myHeight - rightStrip.getIntrinsicHeight(),
                        Math.max(getWidth(),
                                bounds.right + rightStrip.getIntrinsicWidth()),
                        myHeight);
            }
            mStripMoved = false;
        }
        if (leftStrip != null) {
            leftStrip.draw(canvas);
        }
        if (rightStrip != null) {
            rightStrip.draw(canvas);
        }
    }

    public void focusCurrentTab(int index) {
        final int oldTab = mSelectedTab;
        setCurrentTab(index);
        if (oldTab != index) {
            getChildTabViewAt(index).requestFocus();
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        final int count = getTabCount();
        for (int i = 0; i < count; i++) {
            getChildTabViewAt(i).setEnabled(enabled);
        }
    }

    @Override
    public void addView(View child) {
        if (child.getLayoutParams() == null) {
            final LinearLayout.LayoutParams lp = new LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1.0f);
            lp.setMargins(0, 0, 0, 0);
            child.setLayoutParams(lp);
        }
        child.setFocusable(true);
        child.setClickable(true);
        super.addView(child);
        child.setOnClickListener(v ->
                mSelectionChangedListener.onTabSelectionChanged(
                        indexOfChild(v), true));
    }

    @Override
    public void removeAllViews() {
        super.removeAllViews();
        mSelectedTab = -1;
    }

    interface OnTabSelectionChanged {
        void onTabSelectionChanged(int tabIndex, boolean clicked);
    }
}
