package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.AttributeSet;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code AdaptiveIconDrawable}: the launcher icon behind
 * {@code <adaptive-icon><background/><foreground/></adaptive-icon>}. The host
 * draws the caller's artwork without a system-defined mask, so both layers
 * are painted over the full bounds; the icon still shows its intended
 * background and foreground instead of failing inflation.
 */
public class AdaptiveIconDrawable extends Drawable implements Drawable.Callback {

    private static final int ATTR_DRAWABLE = 0x01010199;
    private static final int ATTR_SRC = 0x01010119;

    private Drawable mBackground;
    private Drawable mForeground;
    private int mAlpha = 255;
    private ColorFilter mColorFilter;

    public AdaptiveIconDrawable() {
    }

    public Drawable getBackground() {
        return mBackground;
    }

    public Drawable getForeground() {
        return mForeground;
    }

    public void setBackgroundDrawable(Drawable background) {
        mBackground = adopt(background);
        invalidateSelf();
    }

    public void setForeground(Drawable foreground) {
        mForeground = adopt(foreground);
        invalidateSelf();
    }

    private Drawable adopt(Drawable drawable) {
        if (drawable == null) {
            return null;
        }
        drawable.setCallback(this);
        drawable.setVisible(isVisible(), true);
        drawable.setState(getState());
        drawable.setLevel(getLevel());
        drawable.setBounds(getBounds());
        drawable.setLayoutDirection(getLayoutDirection());
        return drawable;
    }

    @Override
    public void draw(Canvas canvas) {
        if (mBackground != null) {
            mBackground.setBounds(getBounds());
            mBackground.draw(canvas);
        }
        if (mForeground != null) {
            mForeground.setBounds(getBounds());
            mForeground.draw(canvas);
        }
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        if (mBackground != null) {
            mBackground.setBounds(bounds);
        }
        if (mForeground != null) {
            mForeground.setBounds(bounds);
        }
    }

    @Override
    public int getIntrinsicWidth() {
        int width = -1;
        if (mBackground != null) {
            width = Math.max(width, mBackground.getIntrinsicWidth());
        }
        if (mForeground != null) {
            width = Math.max(width, mForeground.getIntrinsicWidth());
        }
        return width;
    }

    @Override
    public int getIntrinsicHeight() {
        int height = -1;
        if (mBackground != null) {
            height = Math.max(height, mBackground.getIntrinsicHeight());
        }
        if (mForeground != null) {
            height = Math.max(height, mForeground.getIntrinsicHeight());
        }
        return height;
    }

    @Override
    public int getAlpha() {
        return mAlpha;
    }

    @Override
    public void setAlpha(int alpha) {
        mAlpha = alpha;
        if (mBackground != null) {
            mBackground.setAlpha(alpha);
        }
        if (mForeground != null) {
            mForeground.setAlpha(alpha);
        }
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        mColorFilter = colorFilter;
        if (mBackground != null) {
            mBackground.setColorFilter(colorFilter);
        }
        if (mForeground != null) {
            mForeground.setColorFilter(colorFilter);
        }
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        int opacity = PixelFormat.TRANSPARENT;
        if (mBackground != null) {
            opacity = Drawable.resolveOpacity(opacity, mBackground.getOpacity());
        }
        if (mForeground != null) {
            opacity = Drawable.resolveOpacity(opacity, mForeground.getOpacity());
        }
        return opacity;
    }

    @Override
    public boolean isStateful() {
        return (mBackground != null && mBackground.isStateful())
                || (mForeground != null && mForeground.isStateful());
    }

    @Override
    protected boolean onStateChange(int[] stateSet) {
        boolean changed = false;
        if (mBackground != null) {
            changed |= mBackground.setState(stateSet);
        }
        if (mForeground != null) {
            changed |= mForeground.setState(stateSet);
        }
        return changed;
    }

    @Override
    public void setTintList(ColorStateList tint) {
        super.setTintList(tint);
        if (mBackground != null) {
            mBackground.setTintList(tint);
        }
        if (mForeground != null) {
            mForeground.setTintList(tint);
        }
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        if (mBackground != null) {
            mBackground.setVisible(visible, restart);
        }
        if (mForeground != null) {
            mForeground.setVisible(visible, restart);
        }
        return changed;
    }

    @Override
    public void invalidateDrawable(Drawable who) {
        invalidateSelf();
    }

    @Override
    public void scheduleDrawable(Drawable who, Runnable what, long when) {
        scheduleSelf(what, when);
    }

    @Override
    public void unscheduleDrawable(Drawable who, Runnable what) {
        unscheduleSelf(what);
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        final int rootDepth = parser.getDepth();
        int type;
        while ((type = parser.next()) != XmlPullParser.END_DOCUMENT) {
            if (type == XmlPullParser.END_TAG
                    && parser.getDepth() == rootDepth) {
                break;
            }
            if (type != XmlPullParser.START_TAG) {
                continue;
            }
            String name = parser.getName();
            if (!"background".equals(name) && !"foreground".equals(name)) {
                continue;
            }
            AttributeSet childAttrs = parser instanceof AttributeSet
                    ? (AttributeSet) parser : null;
            android.content.res.TypedArray a = resources.obtainAttributes(
                    childAttrs, new int[] {ATTR_DRAWABLE, ATTR_SRC});
            try {
                int drawableId = a.getResourceId(0, 0);
                if (drawableId == 0) {
                    drawableId = a.getResourceId(1, 0);
                }
                if (drawableId == 0) {
                    continue;
                }
                Drawable drawable = resources.getDrawable(drawableId, theme);
                if ("background".equals(name)) {
                    setBackgroundDrawable(drawable);
                } else {
                    setForeground(drawable);
                }
            } finally {
                a.recycle();
            }
        }
    }
}