package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code LayerDrawable}: an ordered stack of drawables, inflated from
 * {@code <layer-list><item .../></layer-list>}. Supports per-layer gravity,
 * insets and explicit sizes, nested or stacked padding and child property
 * propagation.
 */
public class LayerDrawable extends Drawable implements Drawable.Callback {

    public static final int PADDING_MODE_NEST = 0;
    public static final int PADDING_MODE_STACK = 1;
    public static final int INSET_UNDEFINED = Integer.MIN_VALUE;

    private static final int ATTR_DRAWABLE = 0x01010199;
    private static final int ATTR_LEFT = 0x010101AD;
    private static final int ATTR_TOP = 0x010101AE;
    private static final int ATTR_RIGHT = 0x010101AF;
    private static final int ATTR_BOTTOM = 0x010101B0;
    private static final int ATTR_WIDTH = 0x01010159;
    private static final int ATTR_HEIGHT = 0x01010155;
    private static final int ATTR_GRAVITY = 0x010100AF;
    private static final int ATTR_ID = 0x010100D0;
    private static final int[] ATTRS = {
            ATTR_DRAWABLE, ATTR_LEFT, ATTR_TOP, ATTR_RIGHT, ATTR_BOTTOM,
            ATTR_WIDTH, ATTR_HEIGHT, ATTR_GRAVITY, ATTR_ID };

    private static final class Layer {
        private Drawable drawable;
        private int id;
        private int insetL;
        private int insetT;
        private int insetR;
        private int insetB;
        private int insetS = INSET_UNDEFINED;
        private int insetE = INSET_UNDEFINED;
        private int width = -1;
        private int height = -1;
        private int gravity = Gravity.NO_GRAVITY;

        private Layer(Drawable drawable) {
            this.drawable = drawable;
        }
    }

    private final List<Layer> mLayers = new ArrayList<>();
    private int[] mPaddingL;
    private int[] mPaddingT;
    private int[] mPaddingR;
    private int[] mPaddingB;
    private int mPaddingLeft = -1;
    private int mPaddingTop = -1;
    private int mPaddingRight = -1;
    private int mPaddingBottom = -1;
    private int mPaddingStart = -1;
    private int mPaddingEnd = -1;
    private int mPaddingMode = PADDING_MODE_NEST;
    private int mOpacityOverride = PixelFormat.UNKNOWN;
    private Rect mHotspotBounds;

    private final Rect mTmpRect = new Rect();
    private final Rect mTmpOutRect = new Rect();
    private final Rect mTmpContainer = new Rect();

    public LayerDrawable(Drawable[] layers) {
        if (layers == null) {
            throw new IllegalArgumentException("layers must be non-null");
        }
        for (Drawable drawable : layers) {
            Layer layer = new Layer(drawable);
            if (drawable != null) {
                drawable.setCallback(this);
                drawable.setLayoutDirection(getLayoutDirection());
                drawable.setVisible(isVisible(), false);
            }
            mLayers.add(layer);
        }
        ensurePadding();
        refreshPadding();
    }

    public LayerDrawable() {
    }

    public int addLayer(Drawable drawable) {
        Layer layer = new Layer(drawable);
        int index = mLayers.size();
        mLayers.add(layer);
        if (drawable != null) {
            drawable.setCallback(this);
            drawable.setLayoutDirection(getLayoutDirection());
            drawable.setVisible(isVisible(), false);
        }
        ensurePadding();
        refreshChildPadding(index, layer);
        return index;
    }

    private int addLayerInternal(Layer layer) {
        int index = mLayers.size();
        mLayers.add(layer);
        ensurePadding();
        refreshChildPadding(index, layer);
        return index;
    }

    public int getNumberOfLayers() {
        return mLayers.size();
    }

    public Drawable getDrawable(int index) {
        return mLayers.get(index).drawable;
    }

    public void setDrawable(int index, Drawable drawable) {
        Layer layer = mLayers.get(index);
        if (layer.drawable != null) {
            if (drawable != null) {
                Rect bounds = layer.drawable.getBounds();
                drawable.setBounds(bounds);
            }
            layer.drawable.setCallback(null);
        }
        if (drawable != null) {
            drawable.setCallback(this);
        }
        layer.drawable = drawable;
        ensurePadding();
        refreshChildPadding(index, layer);
        if (drawable != null) {
            updateLayerBounds(getBounds());
        }
        invalidateSelf();
    }

    public int getId(int index) {
        return mLayers.get(index).id;
    }

    public void setId(int index, int id) {
        mLayers.get(index).id = id;
    }

    public int indexOfChild(Drawable child) {
        for (int i = 0; i < mLayers.size(); i++) {
            if (mLayers.get(i).drawable == child) {
                return i;
            }
        }
        return -1;
    }

    public Drawable findDrawableByLayerId(int id) {
        for (int i = mLayers.size() - 1; i >= 0; i--) {
            if (mLayers.get(i).id == id) {
                return mLayers.get(i).drawable;
            }
        }
        return null;
    }

    public int findIndexByLayerId(int id) {
        for (int i = 0; i < mLayers.size(); i++) {
            if (mLayers.get(i).id == id) {
                return i;
            }
        }
        return -1;
    }

    public boolean setDrawableByLayerId(int id, Drawable drawable) {
        int index = findIndexByLayerId(id);
        if (index < 0) {
            return false;
        }
        setDrawable(index, drawable);
        return true;
    }

    public void setLayerSize(int index, int w, int h) {
        Layer layer = mLayers.get(index);
        layer.width = w;
        layer.height = h;
        onLayerChanged();
    }

    public void setLayerWidth(int index, int w) {
        mLayers.get(index).width = w;
        onLayerChanged();
    }

    public int getLayerWidth(int index) {
        return mLayers.get(index).width;
    }

    public void setLayerHeight(int index, int h) {
        mLayers.get(index).height = h;
        onLayerChanged();
    }

    public int getLayerHeight(int index) {
        return mLayers.get(index).height;
    }

    public void setLayerGravity(int index, int gravity) {
        mLayers.get(index).gravity = gravity;
        onLayerChanged();
    }

    public int getLayerGravity(int index) {
        return mLayers.get(index).gravity;
    }

    public void setLayerInset(int index, int l, int t, int r, int b) {
        setLayerInsetInternal(index, l, t, r, b, INSET_UNDEFINED,
                INSET_UNDEFINED);
    }

    public void setLayerInsetRelative(int index, int s, int t, int e, int b) {
        setLayerInsetInternal(index, 0, t, 0, b, s, e);
    }

    private void setLayerInsetInternal(int index, int l, int t, int r, int b,
            int s, int e) {
        Layer layer = mLayers.get(index);
        layer.insetL = l;
        layer.insetT = t;
        layer.insetR = r;
        layer.insetB = b;
        layer.insetS = s;
        layer.insetE = e;
        onLayerChanged();
    }

    public void setLayerInsetLeft(int index, int l) {
        mLayers.get(index).insetL = l;
        onLayerChanged();
    }

    public int getLayerInsetLeft(int index) {
        return mLayers.get(index).insetL;
    }

    public void setLayerInsetRight(int index, int r) {
        mLayers.get(index).insetR = r;
        onLayerChanged();
    }

    public int getLayerInsetRight(int index) {
        return mLayers.get(index).insetR;
    }

    public void setLayerInsetTop(int index, int t) {
        mLayers.get(index).insetT = t;
        onLayerChanged();
    }

    public int getLayerInsetTop(int index) {
        return mLayers.get(index).insetT;
    }

    public void setLayerInsetBottom(int index, int b) {
        mLayers.get(index).insetB = b;
        onLayerChanged();
    }

    public int getLayerInsetBottom(int index) {
        return mLayers.get(index).insetB;
    }

    public void setLayerInsetStart(int index, int s) {
        mLayers.get(index).insetS = s;
        onLayerChanged();
    }

    public int getLayerInsetStart(int index) {
        return mLayers.get(index).insetS;
    }

    public void setLayerInsetEnd(int index, int e) {
        mLayers.get(index).insetE = e;
        onLayerChanged();
    }

    public int getLayerInsetEnd(int index) {
        return mLayers.get(index).insetE;
    }

    private void onLayerChanged() {
        updateLayerBounds(getBounds());
        invalidateSelf();
    }

    public void setPaddingMode(int mode) {
        if (mPaddingMode != mode) {
            mPaddingMode = mode;
            updateLayerBounds(getBounds());
            invalidateSelf();
        }
    }

    public int getPaddingMode() {
        return mPaddingMode;
    }

    public void setPadding(int left, int top, int right, int bottom) {
        mPaddingLeft = left;
        mPaddingTop = top;
        mPaddingRight = right;
        mPaddingBottom = bottom;
        mPaddingStart = -1;
        mPaddingEnd = -1;
        updateLayerBounds(getBounds());
        invalidateSelf();
    }

    public void setPaddingRelative(int start, int top, int end, int bottom) {
        mPaddingStart = start;
        mPaddingTop = top;
        mPaddingEnd = end;
        mPaddingBottom = bottom;
        mPaddingLeft = -1;
        mPaddingRight = -1;
        updateLayerBounds(getBounds());
        invalidateSelf();
    }

    public int getLeftPadding() {
        return mPaddingLeft;
    }

    public int getRightPadding() {
        return mPaddingRight;
    }

    public int getStartPadding() {
        return mPaddingStart;
    }

    public int getEndPadding() {
        return mPaddingEnd;
    }

    public int getTopPadding() {
        return mPaddingTop;
    }

    public int getBottomPadding() {
        return mPaddingBottom;
    }

    @Override
    public boolean getPadding(Rect padding) {
        ensurePadding();
        if (mPaddingMode == PADDING_MODE_NEST) {
            computeNestedPadding(padding);
        } else {
            computeStackedPadding(padding);
        }

        final boolean isLayoutRtl = getLayoutDirection()
                == View.LAYOUT_DIRECTION_RTL;
        final int paddingRtlL = isLayoutRtl ? mPaddingEnd : mPaddingStart;
        final int paddingRtlR = isLayoutRtl ? mPaddingStart : mPaddingEnd;
        final int paddingL = paddingRtlL >= 0 ? paddingRtlL : mPaddingLeft;
        final int paddingR = paddingRtlR >= 0 ? paddingRtlR : mPaddingRight;

        if (paddingL >= 0) {
            padding.left = paddingL;
        }
        if (mPaddingTop >= 0) {
            padding.top = mPaddingTop;
        }
        if (paddingR >= 0) {
            padding.right = paddingR;
        }
        if (mPaddingBottom >= 0) {
            padding.bottom = mPaddingBottom;
        }
        return padding.left != 0 || padding.top != 0
                || padding.right != 0 || padding.bottom != 0;
    }

    private void computeNestedPadding(Rect padding) {
        padding.set(0, 0, 0, 0);
        for (int i = 0; i < mLayers.size(); i++) {
            refreshChildPadding(i, mLayers.get(i));
            padding.left += mPaddingL[i];
            padding.top += mPaddingT[i];
            padding.right += mPaddingR[i];
            padding.bottom += mPaddingB[i];
        }
    }

    private void computeStackedPadding(Rect padding) {
        padding.set(0, 0, 0, 0);
        for (int i = 0; i < mLayers.size(); i++) {
            refreshChildPadding(i, mLayers.get(i));
            padding.left = Math.max(padding.left, mPaddingL[i]);
            padding.top = Math.max(padding.top, mPaddingT[i]);
            padding.right = Math.max(padding.right, mPaddingR[i]);
            padding.bottom = Math.max(padding.bottom, mPaddingB[i]);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.draw(canvas);
            }
        }
    }

    @Override
    public void getOutline(Outline outline) {
        for (Layer layer : mLayers) {
            Drawable dr = layer.drawable;
            if (dr != null) {
                dr.getOutline(outline);
                if (!outline.isEmpty()) {
                    return;
                }
            }
        }
    }

    @Override
    public void setHotspot(float x, float y) {
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setHotspot(x, y);
            }
        }
    }

    @Override
    public void setHotspotBounds(int left, int top, int right, int bottom) {
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setHotspotBounds(left, top, right, bottom);
            }
        }
        if (mHotspotBounds == null) {
            mHotspotBounds = new Rect(left, top, right, bottom);
        } else {
            mHotspotBounds.set(left, top, right, bottom);
        }
    }

    @Override
    public void getHotspotBounds(Rect outRect) {
        if (mHotspotBounds != null) {
            outRect.set(mHotspotBounds);
        } else {
            super.getHotspotBounds(outRect);
        }
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setVisible(visible, restart);
            }
        }
        return changed;
    }

    @Override
    public void setDither(boolean dither) {
        super.setDither(dither);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setDither(dither);
            }
        }
    }

    @Override
    public void setFilterBitmap(boolean filter) {
        super.setFilterBitmap(filter);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setFilterBitmap(filter);
            }
        }
    }

    @Override
    public int getAlpha() {
        Drawable dr = getFirstNonNullDrawable();
        return dr != null ? dr.getAlpha() : super.getAlpha();
    }

    @Override
    public void setAlpha(int alpha) {
        super.setAlpha(alpha);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setAlpha(alpha);
            }
        }
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        super.setColorFilter(colorFilter);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setColorFilter(colorFilter);
            }
        }
    }

    @Override
    public void clearColorFilter() {
        super.clearColorFilter();
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.clearColorFilter();
            }
        }
    }

    @Override
    public void setTintList(ColorStateList tint) {
        super.setTintList(tint);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setTintList(tint);
            }
        }
    }

    @Override
    public void setTintBlendMode(BlendMode blendMode) {
        super.setTintBlendMode(blendMode);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setTintBlendMode(blendMode);
            }
        }
    }

    @Override
    public void setTintMode(android.graphics.PorterDuff.Mode tintMode) {
        super.setTintMode(tintMode);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setTintMode(tintMode);
            }
        }
    }

    private Drawable getFirstNonNullDrawable() {
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                return layer.drawable;
            }
        }
        return null;
    }

    public void setOpacity(int opacity) {
        mOpacityOverride = opacity;
    }

    @Override
    public int getOpacity() {
        if (mOpacityOverride != PixelFormat.UNKNOWN) {
            return mOpacityOverride;
        }
        int opacity = PixelFormat.TRANSPARENT;
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                opacity = Drawable.resolveOpacity(opacity,
                        layer.drawable.getOpacity());
            }
        }
        return opacity;
    }

    @Override
    public void setAutoMirrored(boolean mirrored) {
        super.setAutoMirrored(mirrored);
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.setAutoMirrored(mirrored);
            }
        }
    }

    @Override
    public void jumpToCurrentState() {
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                layer.drawable.jumpToCurrentState();
            }
        }
    }

    @Override
    public boolean isStateful() {
        for (Layer layer : mLayers) {
            if (layer.drawable != null && layer.drawable.isStateful()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hasFocusStateSpecified() {
        for (Layer layer : mLayers) {
            if (layer.drawable != null
                    && layer.drawable.hasFocusStateSpecified()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean changed = false;
        for (int i = 0; i < mLayers.size(); i++) {
            Layer layer = mLayers.get(i);
            Drawable dr = layer.drawable;
            if (dr != null && dr.isStateful() && dr.setState(state)) {
                refreshChildPadding(i, layer);
                changed = true;
            }
        }
        if (changed) {
            updateLayerBounds(getBounds());
        }
        return changed;
    }

    @Override
    protected boolean onLevelChange(int level) {
        boolean changed = false;
        for (int i = 0; i < mLayers.size(); i++) {
            Layer layer = mLayers.get(i);
            Drawable dr = layer.drawable;
            if (dr != null && dr.setLevel(level)) {
                refreshChildPadding(i, layer);
                changed = true;
            }
        }
        if (changed) {
            updateLayerBounds(getBounds());
        }
        return changed;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        updateLayerBounds(bounds);
    }

    private void updateLayerBounds(Rect bounds) {
        updateLayerBoundsInternal(bounds);
    }

    private void updateLayerBoundsInternal(Rect bounds) {
        ensurePadding();
        refreshPadding();
        int paddingL = 0;
        int paddingT = 0;
        int paddingR = 0;
        int paddingB = 0;
        final int layoutDirection = getLayoutDirection();
        final boolean isLayoutRtl = layoutDirection
                == View.LAYOUT_DIRECTION_RTL;
        final boolean isPaddingNested = mPaddingMode == PADDING_MODE_NEST;

        for (int i = 0; i < mLayers.size(); i++) {
            Layer r = mLayers.get(i);
            Drawable d = r.drawable;
            if (d == null) {
                continue;
            }
            int insetT = r.insetT;
            int insetB = r.insetB;
            int insetRtlL = isLayoutRtl ? r.insetE : r.insetS;
            int insetRtlR = isLayoutRtl ? r.insetS : r.insetE;
            int insetL = insetRtlL == INSET_UNDEFINED ? r.insetL : insetRtlL;
            int insetR = insetRtlR == INSET_UNDEFINED ? r.insetR : insetRtlR;

            Rect container = mTmpContainer;
            container.set(bounds.left + insetL + paddingL,
                    bounds.top + insetT + paddingT,
                    bounds.right - insetR - paddingR,
                    bounds.bottom - insetB - paddingB);

            int intrinsicW = d.getIntrinsicWidth();
            int intrinsicH = d.getIntrinsicHeight();
            int layerW = r.width;
            int layerH = r.height;
            int gravity = resolveGravity(r.gravity, layerW, layerH,
                    intrinsicW, intrinsicH);
            int resolvedW = layerW < 0 ? intrinsicW : layerW;
            int resolvedH = layerH < 0 ? intrinsicH : layerH;
            Gravity.apply(gravity, resolvedW, resolvedH, container,
                    mTmpOutRect, layoutDirection);
            d.setBounds(mTmpOutRect);

            if (isPaddingNested) {
                paddingL += mPaddingL[i];
                paddingR += mPaddingR[i];
                paddingT += mPaddingT[i];
                paddingB += mPaddingB[i];
            }
        }
    }

    private static int resolveGravity(int gravity, int width, int height,
            int intrinsicWidth, int intrinsicHeight) {
        if (!Gravity.isHorizontal(gravity)) {
            if (width < 0) {
                gravity |= Gravity.FILL_HORIZONTAL;
            } else {
                gravity |= Gravity.START;
            }
        }
        if (!Gravity.isVertical(gravity)) {
            if (height < 0) {
                gravity |= Gravity.FILL_VERTICAL;
            } else {
                gravity |= Gravity.TOP;
            }
        }
        if (width < 0 && intrinsicWidth < 0) {
            gravity |= Gravity.FILL_HORIZONTAL;
        }
        if (height < 0 && intrinsicHeight < 0) {
            gravity |= Gravity.FILL_VERTICAL;
        }
        return gravity;
    }

    @Override
    public int getIntrinsicWidth() {
        ensurePadding();
        refreshPadding();
        int width = -1;
        int padL = 0;
        int padR = 0;
        final boolean nest = mPaddingMode == PADDING_MODE_NEST;
        final boolean isLayoutRtl = getLayoutDirection()
                == View.LAYOUT_DIRECTION_RTL;
        for (int i = 0; i < mLayers.size(); i++) {
            Layer r = mLayers.get(i);
            if (r.drawable == null) {
                continue;
            }
            int insetRtlL = isLayoutRtl ? r.insetE : r.insetS;
            int insetRtlR = isLayoutRtl ? r.insetS : r.insetE;
            int insetL = insetRtlL == INSET_UNDEFINED ? r.insetL : insetRtlL;
            int insetR = insetRtlR == INSET_UNDEFINED ? r.insetR : insetRtlR;
            int minWidth = r.width < 0 ? r.drawable.getIntrinsicWidth()
                    : r.width;
            int w = minWidth < 0 ? -1
                    : minWidth + insetL + insetR + padL + padR;
            if (w > width) {
                width = w;
            }
            if (nest) {
                padL += mPaddingL[i];
                padR += mPaddingR[i];
            }
        }
        return width;
    }

    @Override
    public int getIntrinsicHeight() {
        ensurePadding();
        refreshPadding();
        int height = -1;
        int padT = 0;
        int padB = 0;
        final boolean nest = mPaddingMode == PADDING_MODE_NEST;
        for (int i = 0; i < mLayers.size(); i++) {
            Layer r = mLayers.get(i);
            if (r.drawable == null) {
                continue;
            }
            int minHeight = r.height < 0 ? r.drawable.getIntrinsicHeight()
                    : r.height;
            int h = minHeight < 0 ? -1
                    : minHeight + r.insetT + r.insetB + padT + padB;
            if (h > height) {
                height = h;
            }
            if (nest) {
                padT += mPaddingT[i];
                padB += mPaddingB[i];
            }
        }
        return height;
    }

    private boolean refreshChildPadding(int i, Layer r) {
        if (r.drawable != null) {
            Rect rect = mTmpRect;
            r.drawable.getPadding(rect);
            if (rect.left != mPaddingL[i] || rect.top != mPaddingT[i]
                    || rect.right != mPaddingR[i]
                    || rect.bottom != mPaddingB[i]) {
                mPaddingL[i] = rect.left;
                mPaddingT[i] = rect.top;
                mPaddingR[i] = rect.right;
                mPaddingB[i] = rect.bottom;
                return true;
            }
        }
        return false;
    }

    private void ensurePadding() {
        int n = mLayers.size();
        if (mPaddingL != null && mPaddingL.length >= n) {
            return;
        }
        int oldLen = mPaddingL == null ? 0 : mPaddingL.length;
        int[] l = new int[n];
        int[] t = new int[n];
        int[] r = new int[n];
        int[] b = new int[n];
        if (oldLen > 0) {
            System.arraycopy(mPaddingL, 0, l, 0, oldLen);
            System.arraycopy(mPaddingT, 0, t, 0, oldLen);
            System.arraycopy(mPaddingR, 0, r, 0, oldLen);
            System.arraycopy(mPaddingB, 0, b, 0, oldLen);
        }
        mPaddingL = l;
        mPaddingT = t;
        mPaddingR = r;
        mPaddingB = b;
    }

    private void refreshPadding() {
        for (int i = 0; i < mLayers.size(); i++) {
            refreshChildPadding(i, mLayers.get(i));
        }
    }

    @Override
    public boolean onLayoutDirectionChanged(int layoutDirection) {
        boolean changed = false;
        for (Layer layer : mLayers) {
            if (layer.drawable != null) {
                changed |= layer.drawable.setLayoutDirection(layoutDirection);
            }
        }
        updateLayerBounds(getBounds());
        return changed;
    }

    @Override
    public boolean isProjected() {
        if (super.isProjected()) {
            return true;
        }
        for (Layer layer : mLayers) {
            if (layer.drawable != null && layer.drawable.isProjected()) {
                return true;
            }
        }
        return false;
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

    private static TypedArray obtainItemAttributes(Resources resources,
            Resources.Theme theme, AttributeSet attrs) {
        return theme != null
                ? theme.obtainStyledAttributes(attrs, ATTRS, 0, 0)
                : resources.obtainAttributes(attrs, ATTRS);
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        final int innerDepth = parser.getDepth() + 1;
        int type;
        int depth;
        while ((type = parser.next()) != XmlPullParser.END_DOCUMENT
                && ((depth = parser.getDepth()) >= innerDepth
                        || type != XmlPullParser.END_TAG)) {
            if (type != XmlPullParser.START_TAG) {
                continue;
            }
            if (depth > innerDepth || !"item".equals(parser.getName())) {
                continue;
            }
            Layer layer = new Layer(null);
            AttributeSet itemAttrs = parser instanceof AttributeSet
                    ? (AttributeSet) parser : attrs;
            TypedArray a = obtainItemAttributes(resources, theme,
                    itemAttrs);
            try {
                layer.drawable = a.getDrawable(0);
                layer.insetL = a.getDimensionPixelOffset(1, 0);
                layer.insetT = a.getDimensionPixelOffset(2, 0);
                layer.insetR = a.getDimensionPixelOffset(3, 0);
                layer.insetB = a.getDimensionPixelOffset(4, 0);
                layer.width = a.getDimensionPixelSize(5, -1);
                layer.height = a.getDimensionPixelSize(6, -1);
                layer.gravity = a.getInteger(7, Gravity.NO_GRAVITY);
                layer.id = a.getResourceId(8, 0);
            } finally {
                a.recycle();
            }

            if (layer.drawable == null) {
                while ((type = parser.next()) == XmlPullParser.TEXT) {
                }
                if (type != XmlPullParser.START_TAG) {
                    throw new RuntimeException(parser.getPositionDescription()
                            + ": <item> tag requires a 'drawable' attribute "
                            + "or child tag defining a drawable");
                }
                layer.drawable = Drawable.createFromXmlInner(resources,
                        parser, itemAttrs, theme);
            }
            if (layer.drawable != null) {
                layer.drawable.setCallback(this);
                layer.drawable.setLayoutDirection(getLayoutDirection());
                layer.drawable.setVisible(isVisible(), false);
            }
            addLayerInternal(layer);
        }
        ensurePadding();
        refreshPadding();
    }
}
