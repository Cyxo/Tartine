package android.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

/** Tartine: the tab strip, a horizontal row of indicator views. */
public class TabWidget extends LinearLayout {

    private OnTabSelectionChanged mSelectionChangedListener;
    private int mSelectedTab = -1;

    public TabWidget(Context context) {
        this(context, null);
    }

    public TabWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
    }

    void setOnTabSelectionChanged(OnTabSelectionChanged listener) {
        mSelectionChangedListener = listener;
    }

    public void setCurrentTab(int index) {
        if (index < 0 || index >= getChildCount()) {
            return;
        }
        mSelectedTab = index;
    }

    public int getCurrentTab() {
        return mSelectedTab;
    }

    public View getChildTabViewAt(int index) {
        return getChildAt(index);
    }

    public void setDividerDrawable(Drawable drawable) {
    }

    public void setLeftStripDrawable(Drawable drawable) {
    }

    public void setRightStripDrawable(Drawable drawable) {
    }

    public void setStripEnabled(boolean enabled) {
    }

    public void focusCurrentTab(int index) {
        setCurrentTab(index);
    }

    interface OnTabSelectionChanged {
        void onTabSelectionChanged(int tabIndex, boolean clicked);
    }
}
