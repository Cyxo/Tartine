package android.widget;

import android.content.Context;
import android.util.AttributeSet;

/**
 * Tartine: table container, mapped onto the vertical linear layout until the
 * column stretch/shrink model lands. Rows are ordinary children.
 */
public class TableLayout extends LinearLayout {

    private boolean mShrinkAllColumns;
    private boolean mStretchAllColumns;

    public TableLayout(Context context) {
        this(context, null);
    }

    public TableLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
    }

    public void setColumnCollapsed(int columnIndex, boolean isCollapsed) {
    }

    public void setColumnStretchable(int columnIndex, boolean isStretchable) {
    }

    public void setColumnShrinkable(int columnIndex, boolean isShrinkable) {
    }

    public void setShrinkAllColumns(boolean shrinkAllColumns) {
        mShrinkAllColumns = shrinkAllColumns;
    }

    public boolean isShrinkAllColumns() {
        return mShrinkAllColumns;
    }

    public void setStretchAllColumns(boolean stretchAllColumns) {
        mStretchAllColumns = stretchAllColumns;
    }

    public boolean isStretchAllColumns() {
        return mStretchAllColumns;
    }
}
