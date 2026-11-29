package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import java.io.InputStream;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code BitmapDrawable}: wraps a decoded {@link Bitmap}.
 *
 * <p>Encoded resources decode through the renderer seam. The drawable keeps
 * its source id for diagnostics and draws the retained image into its bounds.
 */
public class BitmapDrawable extends Drawable {

    private static final int ATTR_SRC = 0x01010119;
    private static final int ATTR_GRAVITY = 0x010100AF;

    private Bitmap mBitmap;
    private Paint mPaint;
    private ColorFilter mTintFilter;
    private int mGravity;
    private int mTargetDensity;
    private int mSrcResourceId;

    public BitmapDrawable() {
    }

    public BitmapDrawable(Resources resources) {
        mTargetDensity = resources == null ? 0
                : resources.getDisplayMetrics().densityDpi;
    }

    public BitmapDrawable(Bitmap bitmap) {
        mBitmap = bitmap;
    }

    public BitmapDrawable(Resources resources, Bitmap bitmap) {
        this(resources);
        mBitmap = bitmap;
    }

    public BitmapDrawable(Resources resources, InputStream stream) {
        this(resources);
        mBitmap = BitmapFactory.decodeStream(stream);
    }

    public final Bitmap getBitmap() {
        return mBitmap;
    }

    public void setBitmap(Bitmap bitmap) {
        mBitmap = bitmap;
        invalidateSelf();
    }

    public int getGravity() {
        return mGravity;
    }

    public void setGravity(int gravity) {
        mGravity = gravity;
    }

    @Override
    public void draw(Canvas canvas) {
        if (mBitmap == null) {
            return;
        }
        Paint paint = paint();
        // AOSP precedence: an explicit color filter disables the tint. Apply
        // the tint only for the duration of this draw so getColorFilter()
        // keeps answering the guest's own filter.
        final boolean tinted = mTintFilter != null
                && paint.getColorFilter() == null;
        if (tinted) {
            paint.setColorFilter(mTintFilter);
        }
        try {
            canvas.drawBitmap(mBitmap, (Rect) null, getBounds(), paint);
        } finally {
            if (tinted) {
                paint.setColorFilter(null);
            }
        }
    }

    @Override
    public int getIntrinsicWidth() {
        return mBitmap == null ? -1 : mBitmap.getScaledWidth(mTargetDensity);
    }

    @Override
    public int getIntrinsicHeight() {
        return mBitmap == null ? -1 : mBitmap.getScaledHeight(mTargetDensity);
    }

    @Override
    public int getAlpha() {
        return mBitmap == null ? 255 : paint().getAlpha();
    }

    @Override
    public void setAlpha(int alpha) {
        paint().setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        paint().setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public ColorFilter getColorFilter() {
        return paint().getColorFilter();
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
    public void setTintBlendMode(BlendMode blendMode) {
        super.setTintBlendMode(blendMode);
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
        return mBitmap == null ? PixelFormat.TRANSLUCENT
                : PixelFormat.TRANSLUCENT;
    }

    public void setTargetDensity(DisplayMetrics metrics) {
        mTargetDensity = metrics.densityDpi;
    }

    public void setTargetDensity(int density) {
        mTargetDensity = density;
    }

    public int getTargetDensity() {
        return mTargetDensity;
    }

    /** Source resource id retained for diagnostics. */
    int getSrcResourceId() {
        return mSrcResourceId;
    }

    private Paint paint() {
        if (mPaint == null) {
            mPaint = new Paint(Paint.ANTI_ALIAS_FLAG
                    | Paint.FILTER_BITMAP_FLAG);
        }
        return mPaint;
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        android.content.res.TypedArray a = resources.obtainAttributes(attrs,
                new int[] {ATTR_SRC, ATTR_GRAVITY});
        try {
            mSrcResourceId = a.getResourceId(0, 0);
            mGravity = a.getInt(1, mGravity);
            if (mSrcResourceId != 0) {
                mBitmap = BitmapFactory.decodeResource(resources, mSrcResourceId);
            }
        } finally {
            a.recycle();
        }
    }
}
