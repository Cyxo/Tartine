package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/**
 * Tartine: relative container, ported at the layout level the legacy screens
 * need. Children stack vertically until the relative-rule engine lands;
 * measurement still honors each child's intrinsic size.
 */
public class RelativeLayout extends ViewGroup {

    public RelativeLayout(Context context) {
        this(context, null);
    }

    public RelativeLayout(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public RelativeLayout(Context context, AttributeSet attrs,
            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int totalHeight = 0;
        int maxWidth = 0;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            measureChildWithMargins(child,
                    MeasureSpec.makeMeasureSpec(widthSize, MeasureSpec.AT_MOST),
                    0, MeasureSpec.makeMeasureSpec(0,
                            MeasureSpec.UNSPECIFIED), 0);
            maxWidth = Math.max(maxWidth, child.getMeasuredWidth());
            totalHeight += child.getMeasuredHeight();
        }
        int width = widthMode == MeasureSpec.EXACTLY
                ? widthSize : Math.max(maxWidth, getSuggestedMinimumWidth());
        int height = heightMode == MeasureSpec.EXACTLY
                ? MeasureSpec.getSize(heightMeasureSpec) : totalHeight;
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right,
            int bottom) {
        int y = 0;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            int childHeight = child.getMeasuredHeight();
            child.layout(0, y, child.getMeasuredWidth(), y + childHeight);
            y += childHeight;
        }
    }
}
