package android.graphics.drawable;

import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code ScaleDrawable}: scales the wrapped drawable's bounds between its
 * configured gravity anchor and the wrapper's full bounds according to the
 * drawable level.
 */
public class ScaleDrawable extends DrawableWrapper {

    private static final int MAX_LEVEL = 10000;

    private static final int ATTR_DRAWABLE = 0x01010199;
    private static final int ATTR_SCALE_WIDTH = 0x010101FC;
    private static final int ATTR_SCALE_HEIGHT = 0x010101FD;
    private static final int ATTR_SCALE_GRAVITY = 0x010101FE;
    private static final int ATTR_USE_INTRINSIC_SIZE_AS_MIN = 0x01010310;
    private static final int ATTR_LEVEL = 0x01010500;
    private static final int[] ATTRS = {
            ATTR_DRAWABLE, ATTR_SCALE_WIDTH, ATTR_SCALE_HEIGHT,
            ATTR_SCALE_GRAVITY, ATTR_USE_INTRINSIC_SIZE_AS_MIN, ATTR_LEVEL };

    private final Rect mTmpRect = new Rect();
    private float mScaleWidth = -1.0f;
    private float mScaleHeight = -1.0f;
    private int mGravity = Gravity.LEFT;
    private boolean mUseIntrinsicSizeAsMin;
    private int mInitialLevel;

    ScaleDrawable() {
        super(null);
    }

    public ScaleDrawable(Drawable drawable, int gravity, float scaleWidth,
            float scaleHeight) {
        super(null);
        mGravity = gravity;
        mScaleWidth = scaleWidth;
        mScaleHeight = scaleHeight;
        setDrawable(drawable);
    }

    @Override
    public void inflate(Resources r, XmlPullParser parser, AttributeSet attrs,
            Resources.Theme theme) {
        TypedArray a = theme != null
                ? theme.obtainStyledAttributes(attrs, ATTRS, 0, 0)
                : r.obtainAttributes(attrs, ATTRS);
        try {
            mScaleWidth = getPercent(a, 1, mScaleWidth);
            mScaleHeight = getPercent(a, 2, mScaleHeight);
            mGravity = a.getInt(3, mGravity);
            mUseIntrinsicSizeAsMin = a.getBoolean(4, mUseIntrinsicSizeAsMin);
            mInitialLevel = a.getInt(5, 0);
        } finally {
            a.recycle();
        }
        super.inflate(r, parser, attrs, theme);
        setLevel(mInitialLevel);
    }

    private static float getPercent(TypedArray a, int index,
            float defaultValue) {
        int type = a.getType(index);
        if (type == TypedValue.TYPE_FRACTION || type == TypedValue.TYPE_NULL) {
            return a.getFraction(index, 1, 1, defaultValue);
        }
        String s = a.getString(index);
        if (s != null && s.endsWith("%")) {
            return Float.parseFloat(s.substring(0, s.length() - 1)) / 100.0f;
        }
        return defaultValue;
    }

    @Override
    public void draw(Canvas canvas) {
        Drawable d = getDrawable();
        if (d != null && d.getLevel() != 0) {
            d.draw(canvas);
        }
    }

    @Override
    public int getOpacity() {
        Drawable d = getDrawable();
        if (d == null || d.getLevel() == 0) {
            return PixelFormat.TRANSPARENT;
        }
        int opacity = d.getOpacity();
        if (opacity == PixelFormat.OPAQUE && d.getLevel() < MAX_LEVEL) {
            return PixelFormat.TRANSLUCENT;
        }
        return opacity;
    }

    @Override
    protected boolean onLevelChange(int level) {
        super.onLevelChange(level);
        onBoundsChange(getBounds());
        invalidateSelf();
        return true;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        Drawable d = getDrawable();
        if (d == null) {
            return;
        }
        Rect r = mTmpRect;
        int level = getLevel();

        int w = bounds.width();
        if (mScaleWidth > 0) {
            int iw = mUseIntrinsicSizeAsMin ? d.getIntrinsicWidth() : 0;
            w -= (int) ((w - iw) * (MAX_LEVEL - level) * mScaleWidth
                    / MAX_LEVEL);
        }

        int h = bounds.height();
        if (mScaleHeight > 0) {
            int ih = mUseIntrinsicSizeAsMin ? d.getIntrinsicHeight() : 0;
            h -= (int) ((h - ih) * (MAX_LEVEL - level) * mScaleHeight
                    / MAX_LEVEL);
        }

        Gravity.apply(mGravity, w, h, bounds, r, getLayoutDirection());
        if (w > 0 && h > 0) {
            d.setBounds(r.left, r.top, r.right, r.bottom);
        }
    }
}
