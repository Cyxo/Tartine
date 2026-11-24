package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Rect;
import android.util.AttributeSet;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code RippleDrawable}: a {@link LayerDrawable} whose content layer is
 * drawn at rest, wrapped around a masked ripple. The shell has no
 * animator/ripple pipeline yet, so only the content (layer 0) is rendered; the
 * mask (layer 1) and the ripple color are kept for API completeness and
 * {@code getColor}/{@code setColor} round-trips.
 *
 * <p>Extending {@link LayerDrawable} is not incidental: AOSP does the same, and
 * Material's {@code MaterialButtonHelper} stores its ripple in a field typed
 * {@code LayerDrawable}. A shell whose {@code RippleDrawable} were a plain
 * {@code Drawable} would fail that assignment with a {@code ClassCastException}.
 */
public class RippleDrawable extends LayerDrawable {

    private static final int ATTR_COLOR = 0x010101A5;

    private ColorStateList mColor;
    private Drawable mMask;
    private int mRadius;

    public RippleDrawable() {
        super();
    }

    public RippleDrawable(ColorStateList color, Drawable content,
            Drawable mask) {
        super();
        mColor = color;
        mMask = mask;
        if (content != null) {
            addLayer(content);
        }
    }

    public void setColor(ColorStateList color) {
        mColor = color;
        invalidateSelf();
    }

    public ColorStateList getColor() {
        return mColor;
    }

    public void setRadius(int radius) {
        mRadius = radius;
    }

    public int getRadius() {
        return mRadius;
    }

    @Override
    public int getNumberOfLayers() {
        return super.getNumberOfLayers() + (mMask != null ? 1 : 0);
    }

    @Override
    public Drawable getDrawable(int index) {
        if (index == 1) {
            return mMask;
        }
        return super.getDrawable(index);
    }

    @Override
    public void setDrawable(int index, Drawable drawable) {
        if (index == 1) {
            mMask = drawable;
            invalidateSelf();
            return;
        }
        super.setDrawable(index, drawable);
    }

    @Override
    public boolean getPadding(Rect padding) {
        if (super.getNumberOfLayers() == 0) {
            padding.setEmpty();
            return false;
        }
        return super.getDrawable(0).getPadding(padding);
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        if (attrs != null) {
            android.content.res.TypedArray a = resources.obtainAttributes(
                    attrs, new int[] {ATTR_COLOR});
            try {
                mColor = a.getColorStateList(0);
            } finally {
                a.recycle();
            }
        }
        // The base reads the <item> children as the content layers.
        super.inflate(resources, parser, attrs, theme);
    }
}
