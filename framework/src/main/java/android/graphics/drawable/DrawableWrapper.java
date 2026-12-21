package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Insets;
import android.graphics.Outline;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.Region;
import android.util.AttributeSet;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code DrawableWrapper}: a drawable that delegates every drawing
 * concern to an inner drawable while the wrapper owns bounds, state and the
 * callback. Material's {@code MaterialButtonHelper} unwraps a button
 * background through this public type ({@code LayerDrawable} ->
 * {@code InsetDrawable} -> {@code DrawableWrapper.getDrawable()}) to reach
 * the {@code MaterialShapeDrawable} it installed, so the real hierarchy
 * matters, not just the methods.
 */
public class DrawableWrapper extends Drawable implements Drawable.Callback {

    private static final int[] ATTRS = { 0x01010199 };

    private Drawable mDrawable;

    public DrawableWrapper(Drawable dr) {
        setDrawable(dr);
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        if (attrs != null) {
            TypedArray a = theme != null
                    ? theme.obtainStyledAttributes(attrs, ATTRS, 0, 0)
                    : resources.obtainAttributes(attrs, ATTRS);
            try {
                if (a.hasValueOrEmpty(0)) {
                    setDrawable(a.getDrawable(0));
                }
            } finally {
                a.recycle();
            }
        }

        Drawable dr = null;
        int type;
        final int outerDepth = parser.getDepth();
        final AttributeSet innerAttrs = parser instanceof AttributeSet
                ? (AttributeSet) parser : attrs;
        while ((type = parser.next()) != XmlPullParser.END_DOCUMENT
                && (type != XmlPullParser.END_TAG
                        || parser.getDepth() > outerDepth)) {
            if (type == XmlPullParser.START_TAG) {
                Drawable child = Drawable.createFromXmlInner(resources,
                        parser, innerAttrs, theme);
                if (child != null) {
                    dr = child;
                }
            }
        }
        if (dr != null) {
            setDrawable(dr);
        }
    }

    public void setDrawable(Drawable dr) {
        if (mDrawable != null) {
            mDrawable.setCallback(null);
        }
        mDrawable = dr;
        if (dr != null) {
            dr.setCallback(this);
            dr.setVisible(isVisible(), true);
            dr.setState(getState());
            dr.setLevel(getLevel());
            dr.setBounds(getBounds());
            dr.setLayoutDirection(getLayoutDirection());
        }
        invalidateSelf();
    }

    public Drawable getDrawable() {
        return mDrawable;
    }

    @Override
    public void draw(Canvas canvas) {
        if (mDrawable != null) {
            mDrawable.draw(canvas);
        }
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        if (mDrawable != null) {
            mDrawable.setBounds(bounds);
        }
    }

    @Override
    public void applyTheme(Resources.Theme theme) {
        super.applyTheme(theme);
        if (mDrawable != null) {
            mDrawable.applyTheme(theme);
        }
    }

    @Override
    public boolean canApplyTheme() {
        return (mDrawable != null && mDrawable.canApplyTheme())
                || super.canApplyTheme();
    }

    @Override
    public void clearColorFilter() {
        if (mDrawable != null) {
            mDrawable.clearColorFilter();
        } else {
            super.clearColorFilter();
        }
    }

    @Override
    public int getAlpha() {
        return mDrawable != null ? mDrawable.getAlpha() : super.getAlpha();
    }

    @Override
    public int getChangingConfigurations() {
        int wrapped = mDrawable == null ? 0 : mDrawable.getChangingConfigurations();
        return super.getChangingConfigurations() | wrapped;
    }

    @Override
    public ColorFilter getColorFilter() {
        return mDrawable != null ? mDrawable.getColorFilter() : super.getColorFilter();
    }

    @Override
    public Drawable.ConstantState getConstantState() {
        return mDrawable != null ? mDrawable.getConstantState()
                : super.getConstantState();
    }

    @Override
    public Rect getDirtyBounds() {
        return mDrawable != null ? mDrawable.getDirtyBounds() : super.getDirtyBounds();
    }

    @Override
    public void getHotspotBounds(Rect outRect) {
        if (mDrawable != null) {
            mDrawable.getHotspotBounds(outRect);
        } else {
            super.getHotspotBounds(outRect);
        }
    }

    @Override
    public int getIntrinsicHeight() {
        return mDrawable != null ? mDrawable.getIntrinsicHeight() : -1;
    }

    @Override
    public int getIntrinsicWidth() {
        return mDrawable != null ? mDrawable.getIntrinsicWidth() : -1;
    }

    @Override
    public int getLayoutDirection() {
        return mDrawable != null ? mDrawable.getLayoutDirection()
                : super.getLayoutDirection();
    }

    @Override
    public int getMinimumHeight() {
        return mDrawable != null ? mDrawable.getMinimumHeight() : 0;
    }

    @Override
    public int getMinimumWidth() {
        return mDrawable != null ? mDrawable.getMinimumWidth() : 0;
    }

    @Override
    public int getOpacity() {
        return mDrawable != null ? mDrawable.getOpacity() : PixelFormat.TRANSPARENT;
    }

    @Override
    public Insets getOpticalInsets() {
        return mDrawable != null ? mDrawable.getOpticalInsets() : Insets.NONE;
    }

    @Override
    public void getOutline(Outline outline) {
        if (mDrawable != null) {
            mDrawable.getOutline(outline);
        } else {
            super.getOutline(outline);
        }
    }

    @Override
    public boolean getPadding(Rect padding) {
        return mDrawable != null && mDrawable.getPadding(padding);
    }

    @Override
    public Region getTransparentRegion() {
        return mDrawable != null ? mDrawable.getTransparentRegion()
                : super.getTransparentRegion();
    }

    @Override
    public void invalidateDrawable(Drawable who) {
        invalidateSelf();
    }

    @Override
    public boolean isAutoMirrored() {
        return mDrawable != null ? mDrawable.isAutoMirrored() : super.isAutoMirrored();
    }

    @Override
    public boolean isStateful() {
        return mDrawable != null && mDrawable.isStateful();
    }

    @Override
    public void jumpToCurrentState() {
        if (mDrawable != null) {
            mDrawable.jumpToCurrentState();
        }
    }

    @Override
    public Drawable mutate() {
        if (mDrawable != null) {
            mDrawable.mutate();
        }
        return this;
    }

    @Override
    public boolean onLayoutDirectionChanged(int layoutDirection) {
        return mDrawable != null
                && mDrawable.setLayoutDirection(layoutDirection);
    }

    @Override
    protected boolean onLevelChange(int level) {
        return mDrawable != null && mDrawable.setLevel(level);
    }

    @Override
    public boolean hasFocusStateSpecified() {
        return mDrawable != null && mDrawable.hasFocusStateSpecified();
    }

    @Override
    protected boolean onStateChange(int[] state) {
        if (mDrawable != null && mDrawable.isStateful()) {
            final boolean changed = mDrawable.setState(state);
            if (changed) {
                onBoundsChange(getBounds());
            }
            return changed;
        }
        return false;
    }

    @Override
    public void scheduleDrawable(Drawable who, Runnable what, long when) {
        scheduleSelf(what, when);
    }

    @Override
    public void setAlpha(int alpha) {
        if (mDrawable != null) {
            mDrawable.setAlpha(alpha);
        }
    }

    @Override
    public void setAutoMirrored(boolean mirrored) {
        if (mDrawable != null) {
            mDrawable.setAutoMirrored(mirrored);
        }
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        if (mDrawable != null) {
            mDrawable.setColorFilter(colorFilter);
        }
    }

    @Override
    public void setColorFilter(int color, PorterDuff.Mode mode) {
        if (mDrawable != null) {
            mDrawable.setColorFilter(color, mode);
        } else {
            super.setColorFilter(color, mode);
        }
    }

    @Override
    public void setHotspot(float x, float y) {
        if (mDrawable != null) {
            mDrawable.setHotspot(x, y);
        }
    }

    @Override
    public void setHotspotBounds(int left, int top, int right, int bottom) {
        if (mDrawable != null) {
            mDrawable.setHotspotBounds(left, top, right, bottom);
        }
    }

    @Override
    public void setTint(int tint) {
        if (mDrawable != null) {
            mDrawable.setTint(tint);
        } else {
            super.setTint(tint);
        }
    }

    @Override
    public void setTintBlendMode(BlendMode blendMode) {
        if (mDrawable != null) {
            mDrawable.setTintBlendMode(blendMode);
        } else {
            super.setTintBlendMode(blendMode);
        }
    }

    @Override
    public void setTintList(ColorStateList tint) {
        if (mDrawable != null) {
            mDrawable.setTintList(tint);
        } else {
            super.setTintList(tint);
        }
    }

    @Override
    public void setTintMode(PorterDuff.Mode tintMode) {
        if (mDrawable != null) {
            mDrawable.setTintMode(tintMode);
        } else {
            super.setTintMode(tintMode);
        }
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        if (mDrawable != null) {
            mDrawable.setVisible(visible, restart);
        }
        return changed;
    }

    @Override
    public void unscheduleDrawable(Drawable who, Runnable what) {
        unscheduleSelf(what);
    }
}
