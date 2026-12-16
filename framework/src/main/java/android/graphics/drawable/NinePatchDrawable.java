package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.NinePatch;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code NinePatchDrawable}: draws a {@link NinePatch} into its bounds.
 *
 * <p>Intrinsic sizes and content padding are scaled from the bitmap's source
 * density to the drawable's target density, and a density-less canvas gets
 * the same scale transform AOSP applies in {@code NinePatchDrawable.draw} so
 * the fixed edges of a framework nine-patch keep their dp size on a
 * higher-density desktop display.
 */
public class NinePatchDrawable extends Drawable {

    private static final int ATTR_SRC = 0x01010119;

    private NinePatch mNinePatch;
    private Rect mSourcePadding;
    private Rect mPadding;
    private int mTargetDensity = DisplayMetrics.DENSITY_DEFAULT;
    private int mBitmapWidth = -1;
    private int mBitmapHeight = -1;
    private Paint mPaint;
    private ColorFilter mTintFilter;

    public NinePatchDrawable() {
    }

    /** Create from raw nine-patch data, without a density context. */
    @Deprecated
    public NinePatchDrawable(Bitmap bitmap, byte[] chunk, Rect padding,
            String srcName) {
        this(null, bitmap, chunk, padding, srcName);
    }

    /** Create from raw nine-patch data at the resources' target density. */
    public NinePatchDrawable(Resources res, Bitmap bitmap, byte[] chunk,
            Rect padding, String srcName) {
        this(res, new NinePatch(bitmap, chunk, srcName));
        mSourcePadding = padding == null ? null : new Rect(padding);
        computeBitmapSize();
    }

    /** Create from an existing nine-patch, without a density context. */
    @Deprecated
    public NinePatchDrawable(NinePatch patch) {
        this(null, patch);
    }

    /** Create from an existing nine-patch at the resources' density. */
    public NinePatchDrawable(Resources res, NinePatch patch) {
        mNinePatch = patch;
        if (patch != null) {
            mSourcePadding = patch.tartineGetPadding();
            mTargetDensity = res == null ? patch.getDensity()
                    : res.getDisplayMetrics().densityDpi;
        }
        if (mTargetDensity == 0) {
            mTargetDensity = DisplayMetrics.DENSITY_DEFAULT;
        }
        computeBitmapSize();
    }

    public void setTargetDensity(Canvas canvas) {
        setTargetDensity(canvas.getDensity());
    }

    public void setTargetDensity(DisplayMetrics metrics) {
        setTargetDensity(metrics.densityDpi);
    }

    public void setTargetDensity(int density) {
        int resolved = density == 0 ? DisplayMetrics.DENSITY_DEFAULT : density;
        if (mTargetDensity != resolved) {
            mTargetDensity = resolved;
            computeBitmapSize();
            invalidateSelf();
        }
    }

    private void computeBitmapSize() {
        if (mNinePatch == null) {
            mBitmapWidth = -1;
            mBitmapHeight = -1;
            return;
        }
        int sourceDensity = mNinePatch.getDensity() == Bitmap.DENSITY_NONE
                ? mTargetDensity : mNinePatch.getDensity();
        mBitmapWidth = scaleFromDensity(mNinePatch.getWidth(), sourceDensity,
                mTargetDensity);
        mBitmapHeight = scaleFromDensity(mNinePatch.getHeight(), sourceDensity,
                mTargetDensity);
        if (mSourcePadding == null) {
            mPadding = null;
        } else {
            mPadding = new Rect(
                    scaleFromDensity(mSourcePadding.left, sourceDensity,
                            mTargetDensity),
                    scaleFromDensity(mSourcePadding.top, sourceDensity,
                            mTargetDensity),
                    scaleFromDensity(mSourcePadding.right, sourceDensity,
                            mTargetDensity),
                    scaleFromDensity(mSourcePadding.bottom, sourceDensity,
                            mTargetDensity));
        }
    }

    /** AOSP Drawable.scaleFromDensity with sizeToCeil, as NinePatch uses. */
    private static int scaleFromDensity(int pixels, int sourceDensity,
            int targetDensity) {
        if (pixels == 0 || sourceDensity == 0 || targetDensity == 0
                || sourceDensity == targetDensity) {
            return pixels;
        }
        return (pixels * targetDensity + sourceDensity - 1) / sourceDensity;
    }

    @Override
    public int getIntrinsicWidth() {
        return mBitmapWidth;
    }

    @Override
    public int getIntrinsicHeight() {
        return mBitmapHeight;
    }

    @Override
    public boolean getPadding(Rect padding) {
        if (mPadding == null) {
            return super.getPadding(padding);
        }
        padding.set(mPadding);
        return (padding.left | padding.top | padding.right
                | padding.bottom) != 0;
    }

    private Paint paint() {
        if (mPaint == null) {
            // AOSP NinePatchDrawable.getPaint (android-14.0.0_r1): a plain
            // paint with no anti-aliasing, so the nine slices tile on pixel
            // boundaries without fractional-edge seams.
            mPaint = new Paint();
        }
        return mPaint;
    }

    public Paint getPaint() {
        return paint();
    }

    @Override
    public void draw(Canvas canvas) {
        if (mNinePatch == null) {
            return;
        }
        Rect bounds = getBounds();
        if (bounds.width() <= 0 || bounds.height() <= 0) {
            return;
        }
        Paint paint = paint();
        final boolean tinted = mTintFilter != null
                && paint.getColorFilter() == null;
        if (tinted) {
            paint.setColorFilter(mTintFilter);
        }
        try {
            int sourceDensity = mNinePatch.getDensity();
            boolean scaleDensity = canvas.getDensity() == 0
                    && sourceDensity != Bitmap.DENSITY_NONE
                    && sourceDensity != mTargetDensity && mTargetDensity > 0;
            if (!scaleDensity) {
                mNinePatch.draw(canvas, bounds, paint);
                return;
            }
            // AOSP NinePatchDrawable.draw: scale the canvas around the bounds'
            // origin and shrink the bounds back into bitmap pixels, so fixed
            // segments take their density-scaled size on the raster.
            float scale = mTargetDensity / (float) sourceDensity;
            int restoreToCount = canvas.save();
            canvas.scale(scale, scale, bounds.left, bounds.top);
            Rect scaled = new Rect(bounds.left, bounds.top,
                    bounds.left + Math.round(bounds.width() / scale),
                    bounds.top + Math.round(bounds.height() / scale));
            mNinePatch.draw(canvas, scaled, paint);
            canvas.restoreToCount(restoreToCount);
        } finally {
            if (tinted) {
                paint.setColorFilter(null);
            }
        }
    }

    @Override
    public void setAlpha(int alpha) {
        paint().setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public int getAlpha() {
        return mPaint == null ? 255 : mPaint.getAlpha();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        paint().setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public ColorFilter getColorFilter() {
        return mPaint == null ? null : mPaint.getColorFilter();
    }

    @Override
    public void setDither(boolean dither) {
        paint().setDither(dither);
        invalidateSelf();
    }

    @Override
    public void setFilterBitmap(boolean filter) {
        paint().setFilterBitmap(filter);
        invalidateSelf();
    }

    @Override
    public void setTintList(ColorStateList tint) {
        super.setTintList(tint);
        updateTintFilter();
        invalidateSelf();
    }

    @Override
    public void setTintMode(PorterDuff.Mode tintMode) {
        super.setTintMode(tintMode);
        updateTintFilter();
        invalidateSelf();
    }

    @Override
    public boolean isStateful() {
        ColorStateList tint = getTintList();
        return (tint != null && tint.isStateful()) || super.isStateful();
    }

    @Override
    protected boolean onStateChange(int[] stateSet) {
        if (getTintList() != null) {
            updateTintFilter();
            return true;
        }
        return super.onStateChange(stateSet);
    }

    private void updateTintFilter() {
        ColorStateList tint = getTintList();
        if (tint == null) {
            mTintFilter = null;
            return;
        }
        int color = tint.getColorForState(getState(), Color.TRANSPARENT);
        mTintFilter = new PorterDuffColorFilter(color, getTintMode());
    }

    @Override
    public int getOpacity() {
        boolean translucent = mNinePatch == null || mNinePatch.hasAlpha()
                || (mPaint != null && mPaint.getAlpha() < 255);
        return translucent ? PixelFormat.TRANSLUCENT : PixelFormat.OPAQUE;
    }

    /**
     * AOSP {@code <nine-patch>} inflation: the {@code android:src} reference
     * must itself resolve to a nine-patch asset. Loading it through
     * {@link Resources#getDrawable} keeps the marker-border decoding in one
     * place (Resources turns a {@code .9.png} into this drawable).
     */
    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        TypedArray a = resources.obtainAttributes(attrs, new int[] {ATTR_SRC});
        int src;
        try {
            src = a.getResourceId(0, 0);
        } finally {
            a.recycle();
        }
        if (src != 0) {
            Drawable source = resources.getDrawable(src, theme);
            if (source instanceof NinePatchDrawable ninePatch) {
                mNinePatch = ninePatch.mNinePatch;
                mSourcePadding = ninePatch.mSourcePadding == null ? null
                        : new Rect(ninePatch.mSourcePadding);
                mTargetDensity = ninePatch.mTargetDensity;
                computeBitmapSize();
                return;
            }
        }
        throw new UnsupportedOperationException(
                "Tartine: <nine-patch> requires a valid 9-patch src");
    }
}
