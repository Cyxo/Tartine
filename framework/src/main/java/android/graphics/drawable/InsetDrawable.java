package android.graphics.drawable;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.util.AttributeSet;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code InsetDrawable}: a {@link DrawableWrapper} that insets the
 * inner drawable's bounds. Inflated from
 * {@code <inset android:drawable="..." android:insetLeft="...">} and used as
 * the outer layer of Material's button background
 * ({@code LayerDrawable} -> {@code InsetDrawable} -> shape), which is why it
 * must be a {@code DrawableWrapper} for unwrapping code to see the shape.
 */
public class InsetDrawable extends DrawableWrapper {

    private static final int ATTR_DRAWABLE = 0x01010199;
    private static final int ATTR_INSET_LEFT = 0x010101B7;
    private static final int ATTR_INSET_RIGHT = 0x010101B8;
    private static final int ATTR_INSET_TOP = 0x010101B9;
    private static final int ATTR_INSET_BOTTOM = 0x010101BA;
    private static final int ATTR_INSET = 0x010104B5;

    private int mInsetLeft;
    private int mInsetRight;
    private int mInsetTop;
    private int mInsetBottom;

    public InsetDrawable() {
        super(null);
    }

    public InsetDrawable(Drawable drawable, int inset) {
        this(drawable, inset, inset, inset, inset);
    }

    public InsetDrawable(Drawable drawable, int insetLeft, int insetTop,
            int insetRight, int insetBottom) {
        super(drawable);
        mInsetLeft = insetLeft;
        mInsetTop = insetTop;
        mInsetRight = insetRight;
        mInsetBottom = insetBottom;
    }

    @Override
    public void draw(Canvas canvas) {
        Drawable drawable = getDrawable();
        if (drawable == null) {
            return;
        }
        Rect bounds = getBounds();
        drawable.setBounds(bounds.left + mInsetLeft, bounds.top + mInsetTop,
                bounds.right - mInsetRight, bounds.bottom - mInsetBottom);
        drawable.draw(canvas);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        Drawable drawable = getDrawable();
        if (drawable != null) {
            drawable.setBounds(bounds.left + mInsetLeft, bounds.top + mInsetTop,
                    bounds.right - mInsetRight, bounds.bottom - mInsetBottom);
        }
    }

    @Override
    public int getIntrinsicWidth() {
        Drawable drawable = getDrawable();
        if (drawable == null) {
            return -1;
        }
        int width = drawable.getIntrinsicWidth();
        return width < 0 ? -1 : width + mInsetLeft + mInsetRight;
    }

    @Override
    public int getIntrinsicHeight() {
        Drawable drawable = getDrawable();
        if (drawable == null) {
            return -1;
        }
        int height = drawable.getIntrinsicHeight();
        return height < 0 ? -1 : height + mInsetTop + mInsetBottom;
    }

    @Override
    public int getMinimumWidth() {
        Drawable drawable = getDrawable();
        return drawable == null ? 0
                : drawable.getMinimumWidth() + mInsetLeft + mInsetRight;
    }

    @Override
    public int getMinimumHeight() {
        Drawable drawable = getDrawable();
        return drawable == null ? 0
                : drawable.getMinimumHeight() + mInsetTop + mInsetBottom;
    }

    @Override
    public boolean getPadding(Rect padding) {
        Drawable drawable = getDrawable();
        if (drawable == null) {
            return false;
        }
        boolean pad = drawable.getPadding(padding);
        padding.left += mInsetLeft;
        padding.top += mInsetTop;
        padding.right += mInsetRight;
        padding.bottom += mInsetBottom;
        return pad || !padding.isEmpty();
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        android.content.res.TypedArray a = resources.obtainAttributes(attrs,
                new int[] {ATTR_DRAWABLE, ATTR_INSET_LEFT, ATTR_INSET_RIGHT,
                        ATTR_INSET_TOP, ATTR_INSET_BOTTOM, ATTR_INSET});
        try {
            int drawableId = a.getResourceId(0, 0);
            int inset = a.getDimensionPixelSize(5, 0);
            mInsetLeft = a.getDimensionPixelSize(1, inset);
            mInsetRight = a.getDimensionPixelSize(2, inset);
            mInsetTop = a.getDimensionPixelSize(3, inset);
            mInsetBottom = a.getDimensionPixelSize(4, inset);
            if (drawableId != 0) {
                setDrawable(resources.getDrawable(drawableId, theme));
            }
        } finally {
            a.recycle();
        }
    }
}
