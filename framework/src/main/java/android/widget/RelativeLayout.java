package android.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import java.util.HashMap;
import java.util.Map;

/**
 * Relative container with the AOSP rule model: sibling anchors are resolved
 * recursively, parent alignment and margins are honored, and start/end rules
 * resolve against the current layout direction.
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
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() != GONE) {
                measureChildWithMargins(child, widthMeasureSpec, 0,
                        heightMeasureSpec, 0);
            }
        }
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int width = widthMode == MeasureSpec.EXACTLY ? widthSize
                : Math.max(getSuggestedMinimumWidth(), contentWidth());
        if (widthMode == MeasureSpec.AT_MOST) {
            width = Math.min(width, widthSize);
        }
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);
        int knownHeight = heightMode == MeasureSpec.EXACTLY ? heightSize : 0;
        Positions positions = new Positions(width, knownHeight);
        for (int i = 0; i < count; i++) {
            positions.resolve(i);
        }
        if (widthMode != MeasureSpec.EXACTLY) {
            width = Math.max(getSuggestedMinimumWidth(), positions.contentWidth());
            if (widthMode == MeasureSpec.AT_MOST) {
                width = Math.min(width, widthSize);
            }
            positions = new Positions(width, knownHeight);
            for (int i = 0; i < count; i++) {
                positions.resolve(i);
            }
        }
        int height = heightMode == MeasureSpec.EXACTLY ? heightSize
                : Math.max(getSuggestedMinimumHeight(), positions.contentHeight());
        if (heightMode == MeasureSpec.AT_MOST) {
            height = Math.min(height, heightSize);
        }
        setMeasuredDimension(width, height);
    }

    private int contentWidth() {
        int width = getPaddingLeft() + getPaddingRight();
        int content = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) {
                continue;
            }
            LayoutParams params = (LayoutParams) child.getLayoutParams();
            content = Math.max(content, child.getMeasuredWidth()
                    + params.leftMargin + params.rightMargin);
        }
        return width + content;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right,
            int bottom) {
        Positions positions = new Positions(right - left, bottom - top);
        for (int i = 0; i < getChildCount(); i++) {
            positions.resolve(i);
        }
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() != GONE) {
                child.layout(positions.left[i], positions.top[i],
                        positions.right[i], positions.bottom[i]);
            }
        }
    }

    @Override
    public LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new LayoutParams(getContext(), attrs);
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT);
    }

    @Override
    protected LayoutParams generateLayoutParams(ViewGroup.LayoutParams source) {
        return new LayoutParams(source);
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams params) {
        return params instanceof LayoutParams;
    }

    /** Scratch positions for one measure/layout pass. */
    private final class Positions {
        private final int parentWidth;
        private final int parentHeight;
        private final int[] left;
        private final int[] top;
        private final int[] right;
        private final int[] bottom;
        private final byte[] state;
        private final Map<Integer, Integer> ids = new HashMap<>();

        Positions(int width, int height) {
            parentWidth = width;
            parentHeight = height;
            int count = getChildCount();
            left = new int[count];
            top = new int[count];
            right = new int[count];
            bottom = new int[count];
            state = new byte[count];
            for (int i = 0; i < count; i++) {
                int id = getChildAt(i).getId();
                if (id != View.NO_ID) {
                    ids.put(id, i);
                }
            }
        }

        void resolve(int index) {
            if (state[index] == 2) {
                return;
            }
            View child = getChildAt(index);
            if (child.getVisibility() == GONE) {
                state[index] = 2;
                return;
            }
            if (state[index] == 1) {
                // A cyclic rule graph has no AOSP solution either; keeping a
                // deterministic parent anchor is safer than recursing forever.
                LayoutParams params = (LayoutParams) child.getLayoutParams();
                left[index] = getPaddingLeft() + params.leftMargin;
                top[index] = getPaddingTop() + params.topMargin;
                right[index] = left[index] + child.getMeasuredWidth();
                bottom[index] = top[index] + child.getMeasuredHeight();
                state[index] = 2;
                return;
            }
            state[index] = 1;
            LayoutParams params = (LayoutParams) child.getLayoutParams();
            int[] rules = params.mResolvedRules;
            int width = child.getMeasuredWidth();
            int height = child.getMeasuredHeight();
            left[index] = horizontal(index, rules, params, width);
            top[index] = vertical(index, rules, params, height);
            right[index] = left[index] + width;
            bottom[index] = top[index] + height;
            state[index] = 2;
        }

        private int horizontal(int index, int[] rules, LayoutParams params,
                int width) {
            if (rules[LayoutParams.CENTER_IN_PARENT] != 0
                    || rules[LayoutParams.CENTER_HORIZONTAL] != 0) {
                return getPaddingLeft() + (parentWidth - getPaddingLeft()
                        - getPaddingRight() - width) / 2
                        + params.leftMargin - params.rightMargin;
            }
            Integer anchor = anchor(rules, LayoutParams.ALIGN_RIGHT);
            if (anchor != null) {
                resolve(anchor);
                return right[anchor] - width - params.rightMargin;
            }
            anchor = anchor(rules, LayoutParams.ALIGN_LEFT);
            if (anchor != null) {
                resolve(anchor);
                return left[anchor] + params.leftMargin;
            }
            anchor = anchor(rules, LayoutParams.LEFT_OF);
            if (anchor != null) {
                resolve(anchor);
                return left[anchor] - width - params.rightMargin;
            }
            anchor = anchor(rules, LayoutParams.RIGHT_OF);
            if (anchor != null) {
                resolve(anchor);
                return right[anchor] + params.leftMargin;
            }
            if (rules[LayoutParams.ALIGN_PARENT_RIGHT] != 0) {
                return parentWidth - getPaddingRight() - width
                        - params.rightMargin;
            }
            return getPaddingLeft() + params.leftMargin;
        }

        private int vertical(int index, int[] rules, LayoutParams params,
                int height) {
            if (rules[LayoutParams.CENTER_IN_PARENT] != 0
                    || rules[LayoutParams.CENTER_VERTICAL] != 0) {
                return getPaddingTop() + (parentHeight - getPaddingTop()
                        - getPaddingBottom() - height) / 2
                        + params.topMargin - params.bottomMargin;
            }
            Integer anchor = anchor(rules, LayoutParams.ALIGN_BOTTOM);
            if (anchor != null) {
                resolve(anchor);
                return bottom[anchor] - height - params.bottomMargin;
            }
            anchor = anchor(rules, LayoutParams.ALIGN_TOP);
            if (anchor != null) {
                resolve(anchor);
                return top[anchor] + params.topMargin;
            }
            anchor = anchor(rules, LayoutParams.ABOVE);
            if (anchor != null) {
                resolve(anchor);
                return top[anchor] - height - params.bottomMargin;
            }
            anchor = anchor(rules, LayoutParams.BELOW);
            if (anchor != null) {
                resolve(anchor);
                return bottom[anchor] + params.topMargin;
            }
            anchor = anchor(rules, LayoutParams.ALIGN_BASELINE);
            if (anchor != null) {
                View other = getChildAt(anchor);
                View child = getChildAt(index);
                if (other.getBaseline() >= 0 && child.getBaseline() >= 0) {
                    resolve(anchor);
                    return top[anchor] + other.getBaseline()
                            - child.getBaseline() + params.topMargin;
                }
            }
            if (rules[LayoutParams.ALIGN_PARENT_BOTTOM] != 0) {
                return parentHeight - getPaddingBottom() - height
                        - params.bottomMargin;
            }
            return getPaddingTop() + params.topMargin;
        }

        private Integer anchor(int[] rules, int verb) {
            int id = rules[verb];
            if (id == 0 || id == LayoutParams.TRUE) {
                return null;
            }
            return ids.get(id);
        }

        int contentWidth() {
            int width = getPaddingLeft() + getPaddingRight();
            for (int i = 0; i < getChildCount(); i++) {
                if (state[i] == 2 && getChildAt(i).getVisibility() != GONE) {
                    LayoutParams params = (LayoutParams) getChildAt(i)
                            .getLayoutParams();
                    width = Math.max(width, right[i] + params.rightMargin
                            + getPaddingRight());
                }
            }
            return width;
        }

        int contentHeight() {
            int height = getPaddingTop() + getPaddingBottom();
            for (int i = 0; i < getChildCount(); i++) {
                if (state[i] == 2 && getChildAt(i).getVisibility() != GONE) {
                    LayoutParams params = (LayoutParams) getChildAt(i)
                            .getLayoutParams();
                    height = Math.max(height, bottom[i] + params.bottomMargin
                            + getPaddingBottom());
                }
            }
            return height;
        }
    }

    /** AOSP RelativeLayout.LayoutParams and its relative rule table. */
    public static class LayoutParams extends ViewGroup.MarginLayoutParams {
        public static final int LEFT_OF = 0;
        public static final int RIGHT_OF = 1;
        public static final int ABOVE = 2;
        public static final int BELOW = 3;
        public static final int ALIGN_BASELINE = 4;
        public static final int ALIGN_LEFT = 5;
        public static final int ALIGN_TOP = 6;
        public static final int ALIGN_RIGHT = 7;
        public static final int ALIGN_BOTTOM = 8;
        public static final int ALIGN_PARENT_LEFT = 9;
        public static final int ALIGN_PARENT_TOP = 10;
        public static final int ALIGN_PARENT_RIGHT = 11;
        public static final int ALIGN_PARENT_BOTTOM = 12;
        public static final int CENTER_IN_PARENT = 13;
        public static final int CENTER_HORIZONTAL = 14;
        public static final int CENTER_VERTICAL = 15;
        public static final int START_OF = 16;
        public static final int END_OF = 17;
        public static final int ALIGN_START = 18;
        public static final int ALIGN_END = 19;
        public static final int ALIGN_PARENT_START = 20;
        public static final int ALIGN_PARENT_END = 21;
        private static final int TRUE = -1;
        private static final int RULE_COUNT = 22;

        private static final int[] RULE_ATTRS = {
                0x01010182, 0x01010183, 0x01010184, 0x01010185,
                0x01010186, 0x01010187, 0x01010188, 0x01010189,
                0x0101018a, 0x0101018b, 0x0101018c, 0x0101018d,
                0x0101018e, 0x0101018f, 0x01010190, 0x01010191,
                0x010103b7, 0x010103b8, 0x010103b9, 0x010103ba,
                0x010103bb, 0x010103bc};

        private final int[] mRules = new int[RULE_COUNT];
        private final int[] mResolvedRules = new int[RULE_COUNT];
        private int mLayoutDirection = View.LAYOUT_DIRECTION_LTR;

        public LayoutParams(Context context, AttributeSet attrs) {
            super(context, attrs);
            TypedArray a = context.obtainStyledAttributes(attrs, RULE_ATTRS);
            try {
                for (int verb = 0; verb < RULE_COUNT; verb++) {
                    if (isAnchorRule(verb)) {
                        mRules[verb] = a.getResourceId(verb, 0);
                    } else if (a.getBoolean(verb, false)) {
                        mRules[verb] = TRUE;
                    }
                }
            } finally {
                a.recycle();
            }
            resolveLayoutDirection(mLayoutDirection);
        }

        public LayoutParams(int width, int height) {
            super(width, height);
            resolveLayoutDirection(mLayoutDirection);
        }

        public LayoutParams(ViewGroup.LayoutParams source) {
            super(source);
            if (source instanceof LayoutParams relative) {
                System.arraycopy(relative.mRules, 0, mRules, 0, RULE_COUNT);
                mLayoutDirection = relative.mLayoutDirection;
            }
            resolveLayoutDirection(mLayoutDirection);
        }

        public void addRule(int verb) {
            addRule(verb, TRUE);
        }

        public void addRule(int verb, int anchor) {
            checkVerb(verb);
            mRules[verb] = anchor;
            resolveLayoutDirection(mLayoutDirection);
        }

        public int[] getRules() {
            return mRules.clone();
        }

        @Override
        public void resolveLayoutDirection(int layoutDirection) {
            super.resolveLayoutDirection(layoutDirection);
            mLayoutDirection = layoutDirection;
            System.arraycopy(mRules, 0, mResolvedRules, 0, RULE_COUNT);
            boolean rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL;
            if (mRules[START_OF] != 0) {
                mResolvedRules[rtl ? RIGHT_OF : LEFT_OF] = mRules[START_OF];
            }
            if (mRules[END_OF] != 0) {
                mResolvedRules[rtl ? LEFT_OF : RIGHT_OF] = mRules[END_OF];
            }
            if (mRules[ALIGN_START] != 0) {
                mResolvedRules[rtl ? ALIGN_RIGHT : ALIGN_LEFT] = mRules[ALIGN_START];
            }
            if (mRules[ALIGN_END] != 0) {
                mResolvedRules[rtl ? ALIGN_LEFT : ALIGN_RIGHT] = mRules[ALIGN_END];
            }
            if (mRules[ALIGN_PARENT_START] != 0) {
                mResolvedRules[rtl ? ALIGN_PARENT_RIGHT : ALIGN_PARENT_LEFT] =
                        mRules[ALIGN_PARENT_START];
            }
            if (mRules[ALIGN_PARENT_END] != 0) {
                mResolvedRules[rtl ? ALIGN_PARENT_LEFT : ALIGN_PARENT_RIGHT] =
                        mRules[ALIGN_PARENT_END];
            }
        }

        private static boolean isAnchorRule(int verb) {
            return verb <= ALIGN_BASELINE || verb >= START_OF
                    && verb <= ALIGN_END;
        }

        private static void checkVerb(int verb) {
            if (verb < 0 || verb >= RULE_COUNT) {
                throw new IllegalArgumentException("Unknown relative rule: " + verb);
            }
        }
    }
}
