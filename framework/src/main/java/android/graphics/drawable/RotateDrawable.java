package android.graphics.drawable;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.util.AttributeSet;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code RotateDrawable}: a {@link DrawableWrapper} that rotates its
 * content around a pivot. The drawable level (0..10000) interpolates the
 * rotation from {@code fromDegrees} to {@code toDegrees}; pivot fractions are
 * relative to the current bounds.
 */
public class RotateDrawable extends DrawableWrapper {

    private static final int ATTR_DRAWABLE = 0x01010199;
    private static final int ATTR_FROM_DEGREES = 0x010101B3;
    private static final int ATTR_TO_DEGREES = 0x010101B4;
    private static final int ATTR_PIVOT_X = 0x010101B5;
    private static final int ATTR_PIVOT_Y = 0x010101B6;

    private float mFromDegrees;
    private float mToDegrees = 360.0f;
    private float mPivotX = 0.5f;
    private float mPivotY = 0.5f;
    private float mCurrentDegrees;

    public RotateDrawable() {
        super(null);
    }

    /** AOSP level 0 maps to {@code fromDegrees}, 10000 to {@code toDegrees}. */
    private float degreesForLevel(int level) {
        return mFromDegrees + (mToDegrees - mFromDegrees) * (level / 10000.0f);
    }

    @Override
    protected boolean onLevelChange(int level) {
        mCurrentDegrees = degreesForLevel(level);
        invalidateSelf();
        return true;
    }

    @Override
    public void draw(Canvas canvas) {
        Drawable drawable = getDrawable();
        if (drawable == null) {
            return;
        }
        int save = canvas.save();
        android.graphics.Rect bounds = getBounds();
        canvas.rotate(mCurrentDegrees,
                bounds.left + mPivotX * bounds.width(),
                bounds.top + mPivotY * bounds.height());
        drawable.draw(canvas);
        canvas.restoreToCount(save);
    }

    public float getFromDegrees() {
        return mFromDegrees;
    }

    public void setFromDegrees(float fromDegrees) {
        mFromDegrees = fromDegrees;
        invalidateSelf();
    }

    public float getToDegrees() {
        return mToDegrees;
    }

    public void setToDegrees(float toDegrees) {
        mToDegrees = toDegrees;
        invalidateSelf();
    }

    public float getPivotX() {
        return mPivotX;
    }

    public void setPivotX(float pivotX) {
        mPivotX = pivotX;
        invalidateSelf();
    }

    public float getPivotY() {
        return mPivotY;
    }

    public void setPivotY(float pivotY) {
        mPivotY = pivotY;
        invalidateSelf();
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        android.content.res.TypedArray a = resources.obtainAttributes(attrs,
                new int[] {ATTR_DRAWABLE, ATTR_FROM_DEGREES, ATTR_TO_DEGREES,
                        ATTR_PIVOT_X, ATTR_PIVOT_Y});
        try {
            mFromDegrees = a.getFloat(1, mFromDegrees);
            mToDegrees = a.getFloat(2, mToDegrees);
            mPivotX = a.getFloat(3, mPivotX);
            mPivotY = a.getFloat(4, mPivotY);
            int drawableId = a.getResourceId(0, 0);
            if (drawableId != 0) {
                setDrawable(resources.getDrawable(drawableId, theme));
            }
        } finally {
            a.recycle();
        }
        mCurrentDegrees = degreesForLevel(getLevel());
    }
}