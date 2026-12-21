package android.graphics.drawable;

import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.Gravity;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code ClipDrawable}: clips the wrapped drawable's bounds horizontally
 * and/or vertically according to the drawable level.
 */
public class ClipDrawable extends DrawableWrapper {

    public static final int HORIZONTAL = 1;
    public static final int VERTICAL = 2;

    private static final int MAX_LEVEL = 10000;

    private static final int ATTR_DRAWABLE = 0x01010199;
    private static final int ATTR_CLIP_ORIENTATION = 0x0101020A;
    private static final int ATTR_GRAVITY = 0x010100AF;
    private static final int[] ATTRS = {
            ATTR_DRAWABLE, ATTR_CLIP_ORIENTATION, ATTR_GRAVITY };

    private final Rect mTmpRect = new Rect();
    private int mOrientation = HORIZONTAL;
    private int mGravity = Gravity.LEFT;

    ClipDrawable() {
        super(null);
    }

    public ClipDrawable(Drawable drawable, int gravity, int orientation) {
        super(null);
        mOrientation = orientation;
        mGravity = gravity;
        setDrawable(drawable);
    }

    @Override
    public void inflate(Resources r, XmlPullParser parser, AttributeSet attrs,
            Resources.Theme theme) {
        TypedArray a = theme != null
                ? theme.obtainStyledAttributes(attrs, ATTRS, 0, 0)
                : r.obtainAttributes(attrs, ATTRS);
        try {
            mOrientation = a.getInt(1, mOrientation);
            mGravity = a.getInt(2, mGravity);
        } finally {
            a.recycle();
        }
        super.inflate(r, parser, attrs, theme);
    }

    @Override
    protected boolean onLevelChange(int level) {
        super.onLevelChange(level);
        invalidateSelf();
        return true;
    }

    @Override
    public int getOpacity() {
        Drawable dr = getDrawable();
        if (dr == null) {
            return PixelFormat.TRANSPARENT;
        }
        final int opacity = dr.getOpacity();
        if (opacity == PixelFormat.TRANSPARENT || dr.getLevel() == 0) {
            return PixelFormat.TRANSPARENT;
        }
        final int level = getLevel();
        if (level >= MAX_LEVEL) {
            return dr.getOpacity();
        }
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public void draw(Canvas canvas) {
        Drawable dr = getDrawable();
        if (dr == null || dr.getLevel() == 0) {
            return;
        }

        final Rect r = mTmpRect;
        final Rect bounds = getBounds();
        final int level = getLevel();

        int w = bounds.width();
        final int iw = 0;
        if ((mOrientation & HORIZONTAL) != 0) {
            w -= (w - iw) * (MAX_LEVEL - level) / MAX_LEVEL;
        }

        int h = bounds.height();
        final int ih = 0;
        if ((mOrientation & VERTICAL) != 0) {
            h -= (h - ih) * (MAX_LEVEL - level) / MAX_LEVEL;
        }

        Gravity.apply(mGravity, w, h, bounds, r, getLayoutDirection());
        if (w > 0 && h > 0) {
            canvas.save();
            canvas.clipRect(r);
            dr.draw(canvas);
            canvas.restore();
        }
    }
}
