package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.util.AttributeSet;
import android.view.View;

/**
 * AOSP {@code android.widget.ProgressBar}: a drawable-backed progress bar.
 * Indeterminate animations wait for the animation engine; the determinate and
 * drawable-level behavior follows {@code android-14.0.0_r1}.
 */
public class ProgressBar extends View {

    private static final int MAX_LEVEL = 10000;

    static final int ID_BACKGROUND = 0x01020000;
    static final int ID_PROGRESS = 0x0102000D;
    static final int ID_SECONDARY_PROGRESS = 0x0102000F;

    private static final int ATTR_PROGRESS_DRAWABLE = 0x0101013C;
    private static final int ATTR_MIN_WIDTH = 0x0101013F;
    private static final int ATTR_MAX_WIDTH = 0x0101011F;
    private static final int ATTR_MIN_HEIGHT = 0x01010140;
    private static final int ATTR_MAX_HEIGHT = 0x01010120;
    private static final int ATTR_MIN = 0x01010539;
    private static final int ATTR_MAX = 0x01010136;
    private static final int ATTR_PROGRESS = 0x01010137;
    private static final int ATTR_SECONDARY_PROGRESS = 0x01010138;
    private static final int ATTR_INDETERMINATE_DRAWABLE = 0x0101013B;
    private static final int ATTR_INDETERMINATE_ONLY = 0x0101013A;
    private static final int ATTR_INDETERMINATE = 0x01010139;
    private static final int ATTR_MIRROR_FOR_RTL = 0x010103CE;
    private static final int ATTR_PROGRESS_TINT = 0x01010463;
    private static final int ATTR_PROGRESS_TINT_MODE = 0x01010464;
    private static final int ATTR_PROGRESS_BACKGROUND_TINT = 0x01010465;
    private static final int ATTR_PROGRESS_BACKGROUND_TINT_MODE = 0x01010466;
    private static final int ATTR_SECONDARY_PROGRESS_TINT = 0x01010467;
    private static final int ATTR_SECONDARY_PROGRESS_TINT_MODE = 0x01010468;
    private static final int ATTR_INDETERMINATE_TINT = 0x01010469;
    private static final int ATTR_INDETERMINATE_TINT_MODE = 0x0101046A;

    private static final int[] ATTRS = {
            ATTR_PROGRESS_DRAWABLE, ATTR_MIN_WIDTH, ATTR_MAX_WIDTH,
            ATTR_MIN_HEIGHT, ATTR_MAX_HEIGHT, ATTR_MIN, ATTR_MAX,
            ATTR_PROGRESS, ATTR_SECONDARY_PROGRESS,
            ATTR_INDETERMINATE_DRAWABLE, ATTR_INDETERMINATE_ONLY,
            ATTR_INDETERMINATE, ATTR_MIRROR_FOR_RTL,
            ATTR_PROGRESS_TINT, ATTR_PROGRESS_TINT_MODE,
            ATTR_PROGRESS_BACKGROUND_TINT, ATTR_PROGRESS_BACKGROUND_TINT_MODE,
            ATTR_SECONDARY_PROGRESS_TINT, ATTR_SECONDARY_PROGRESS_TINT_MODE,
            ATTR_INDETERMINATE_TINT, ATTR_INDETERMINATE_TINT_MODE };

    private static final class ProgressTintInfo {
        private ColorStateList mProgressTintList;
        private BlendMode mProgressBlendMode;
        private boolean mHasProgressTint;
        private boolean mHasProgressTintMode;

        private ColorStateList mProgressBackgroundTintList;
        private BlendMode mProgressBackgroundBlendMode;
        private boolean mHasProgressBackgroundTint;
        private boolean mHasProgressBackgroundTintMode;

        private ColorStateList mSecondaryProgressTintList;
        private BlendMode mSecondaryProgressBlendMode;
        private boolean mHasSecondaryProgressTint;
        private boolean mHasSecondaryProgressTintMode;

        private ColorStateList mIndeterminateTintList;
        private BlendMode mIndeterminateBlendMode;
        private boolean mHasIndeterminateTint;
        private boolean mHasIndeterminateTintMode;
    }

    int mMinWidth;
    int mMaxWidth;
    int mMinHeight;
    int mMaxHeight;

    private int mProgress;
    private int mSecondaryProgress;
    private int mMin;
    private boolean mMinInitialized;
    private int mMax;
    private boolean mMaxInitialized;

    private boolean mIndeterminate;
    private boolean mOnlyIndeterminate;

    private Drawable mIndeterminateDrawable;
    private Drawable mProgressDrawable;
    private Drawable mCurrentDrawable;
    private ProgressTintInfo mProgressTintInfo;

    private boolean mNoInvalidate;
    private boolean mInDrawing;

    boolean mMirrorForRtl;

    public ProgressBar(Context context) {
        this(context, null);
    }

    public ProgressBar(Context context, AttributeSet attrs) {
        this(context, attrs, 0x01010077);
    }

    public ProgressBar(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public ProgressBar(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);

        initProgressBar();

        final TypedArray a = context.obtainStyledAttributes(
                attrs, ATTRS, defStyleAttr, defStyleRes);
        mNoInvalidate = true;

        final Drawable progressDrawable = a.getDrawable(0);
        if (progressDrawable != null) {
            setProgressDrawable(progressDrawable);
        }

        mMinWidth = a.getDimensionPixelSize(1, mMinWidth);
        mMaxWidth = a.getDimensionPixelSize(2, mMaxWidth);
        mMinHeight = a.getDimensionPixelSize(3, mMinHeight);
        mMaxHeight = a.getDimensionPixelSize(4, mMaxHeight);

        setMin(a.getInt(5, mMin));
        setMax(a.getInt(6, mMax));
        setProgress(a.getInt(7, mProgress));
        setSecondaryProgress(a.getInt(8, mSecondaryProgress));

        final Drawable indeterminateDrawable = a.getDrawable(9);
        if (indeterminateDrawable != null) {
            setIndeterminateDrawable(indeterminateDrawable);
        }

        mOnlyIndeterminate = a.getBoolean(10, mOnlyIndeterminate);
        mNoInvalidate = false;

        setIndeterminate(mOnlyIndeterminate || a.getBoolean(11, mIndeterminate));
        mMirrorForRtl = a.getBoolean(12, mMirrorForRtl);

        if (a.hasValue(14)) {
            ensureTintInfo().mProgressBlendMode = blendModeFromAttr(
                    a.getInt(14, -1));
            mProgressTintInfo.mHasProgressTintMode = true;
        }
        if (a.hasValue(13)) {
            ensureTintInfo().mProgressTintList = a.getColorStateList(13);
            mProgressTintInfo.mHasProgressTint = true;
        }
        if (a.hasValue(16)) {
            ensureTintInfo().mProgressBackgroundBlendMode = blendModeFromAttr(
                    a.getInt(16, -1));
            mProgressTintInfo.mHasProgressBackgroundTintMode = true;
        }
        if (a.hasValue(15)) {
            ensureTintInfo().mProgressBackgroundTintList =
                    a.getColorStateList(15);
            mProgressTintInfo.mHasProgressBackgroundTint = true;
        }
        if (a.hasValue(18)) {
            ensureTintInfo().mSecondaryProgressBlendMode = blendModeFromAttr(
                    a.getInt(18, -1));
            mProgressTintInfo.mHasSecondaryProgressTintMode = true;
        }
        if (a.hasValue(17)) {
            ensureTintInfo().mSecondaryProgressTintList =
                    a.getColorStateList(17);
            mProgressTintInfo.mHasSecondaryProgressTint = true;
        }
        if (a.hasValue(20)) {
            ensureTintInfo().mIndeterminateBlendMode = blendModeFromAttr(
                    a.getInt(20, -1));
            mProgressTintInfo.mHasIndeterminateTintMode = true;
        }
        if (a.hasValue(19)) {
            ensureTintInfo().mIndeterminateTintList = a.getColorStateList(19);
            mProgressTintInfo.mHasIndeterminateTint = true;
        }
        a.recycle();

        applyProgressTints();
        applyIndeterminateTint();
    }

    private void initProgressBar() {
        mMin = 0;
        mMax = 100;
        mProgress = 0;
        mSecondaryProgress = 0;
        mIndeterminate = false;
        mOnlyIndeterminate = false;
        mMinWidth = 24;
        mMaxWidth = 48;
        mMinHeight = 24;
        mMaxHeight = 48;
    }

    public void setMinWidth(int minWidth) {
        mMinWidth = minWidth;
        requestLayout();
        invalidate();
    }

    public int getMinWidth() {
        return mMinWidth;
    }

    public void setMaxWidth(int maxWidth) {
        mMaxWidth = maxWidth;
        requestLayout();
        invalidate();
    }

    public int getMaxWidth() {
        return mMaxWidth;
    }

    public void setMinHeight(int minHeight) {
        mMinHeight = minHeight;
        requestLayout();
        invalidate();
    }

    public int getMinHeight() {
        return mMinHeight;
    }

    public void setMaxHeight(int maxHeight) {
        mMaxHeight = maxHeight;
        requestLayout();
        invalidate();
    }

    public int getMaxHeight() {
        return mMaxHeight;
    }

    public synchronized boolean isIndeterminate() {
        return mIndeterminate;
    }

    public synchronized void setIndeterminate(boolean indeterminate) {
        if ((!mOnlyIndeterminate || !mIndeterminate)
                && indeterminate != mIndeterminate) {
            mIndeterminate = indeterminate;
            if (indeterminate) {
                swapCurrentDrawable(mIndeterminateDrawable);
            } else {
                swapCurrentDrawable(mProgressDrawable);
            }
            postInvalidate();
        }
    }

    private void swapCurrentDrawable(Drawable newDrawable) {
        final Drawable oldDrawable = mCurrentDrawable;
        mCurrentDrawable = newDrawable;

        if (oldDrawable != mCurrentDrawable) {
            if (oldDrawable != null) {
                oldDrawable.setVisible(false, false);
            }
            if (mCurrentDrawable != null) {
                mCurrentDrawable.setVisible(
                        getWindowVisibility() == VISIBLE && isShown(), false);
            }
        }
    }

    public Drawable getIndeterminateDrawable() {
        return mIndeterminateDrawable;
    }

    public void setIndeterminateDrawable(Drawable d) {
        if (mIndeterminateDrawable != d) {
            if (mIndeterminateDrawable != null) {
                mIndeterminateDrawable.setCallback(null);
                unscheduleDrawable(mIndeterminateDrawable);
            }
            mIndeterminateDrawable = d;
            if (d != null) {
                d.setCallback(this);
                d.setLayoutDirection(getLayoutDirection());
                if (d.isStateful()) {
                    d.setState(getDrawableState());
                }
                applyIndeterminateTint();
            }
            if (mIndeterminate) {
                swapCurrentDrawable(d);
                postInvalidate();
            }
        }
    }

    public void setIndeterminateDrawableTiled(Drawable d) {
        setIndeterminateDrawable(d);
    }

    private ProgressTintInfo ensureTintInfo() {
        if (mProgressTintInfo == null) {
            mProgressTintInfo = new ProgressTintInfo();
        }
        return mProgressTintInfo;
    }

    public void setIndeterminateTintList(ColorStateList tint) {
        ensureTintInfo().mIndeterminateTintList = tint;
        mProgressTintInfo.mHasIndeterminateTint = true;
        if (mIndeterminateDrawable != null) {
            applyIndeterminateTint();
        }
    }

    public ColorStateList getIndeterminateTintList() {
        return mProgressTintInfo != null
                ? mProgressTintInfo.mIndeterminateTintList : null;
    }

    public void setIndeterminateTintMode(PorterDuff.Mode tintMode) {
        setIndeterminateTintBlendMode(tintMode == null ? null
                : blendModeFromPorterDuff(tintMode));
    }

    public void setIndeterminateTintBlendMode(BlendMode blendMode) {
        ensureTintInfo().mIndeterminateBlendMode = blendMode;
        mProgressTintInfo.mHasIndeterminateTintMode = true;
        if (mIndeterminateDrawable != null) {
            applyIndeterminateTint();
        }
    }

    public PorterDuff.Mode getIndeterminateTintMode() {
        BlendMode mode = getIndeterminateTintBlendMode();
        return mode != null ? porterDuffModeFromBlend(mode) : null;
    }

    public BlendMode getIndeterminateTintBlendMode() {
        return mProgressTintInfo != null
                ? mProgressTintInfo.mIndeterminateBlendMode : null;
    }

    private void applyIndeterminateTint() {
        if (mIndeterminateDrawable != null && mProgressTintInfo != null) {
            if (mProgressTintInfo.mHasIndeterminateTint
                    || mProgressTintInfo.mHasIndeterminateTintMode) {
                final Drawable target = mIndeterminateDrawable.mutate();
                if (target != null) {
                    if (mProgressTintInfo.mHasIndeterminateTint) {
                        target.setTintList(
                                mProgressTintInfo.mIndeterminateTintList);
                    }
                    if (mProgressTintInfo.mHasIndeterminateTintMode) {
                        target.setTintBlendMode(
                                mProgressTintInfo.mIndeterminateBlendMode);
                    }
                    if (target.isStateful()) {
                        target.setState(getDrawableState());
                    }
                }
            }
        }
    }

    public Drawable getProgressDrawable() {
        return mProgressDrawable;
    }

    public void setProgressDrawable(Drawable d) {
        if (mProgressDrawable != d) {
            if (mProgressDrawable != null) {
                mProgressDrawable.setCallback(null);
                unscheduleDrawable(mProgressDrawable);
            }
            mProgressDrawable = d;
            if (d != null) {
                d.setCallback(this);
                d.setLayoutDirection(getLayoutDirection());
                if (d.isStateful()) {
                    d.setState(getDrawableState());
                }
                int drawableHeight = d.getMinimumHeight();
                if (mMaxHeight < drawableHeight) {
                    mMaxHeight = drawableHeight;
                    requestLayout();
                }
                applyProgressTints();
            }
            if (!mIndeterminate) {
                swapCurrentDrawable(d);
                postInvalidate();
            }
            updateDrawableBounds(getWidth(), getHeight());
            updateDrawableState();
            doRefreshProgress(ID_PROGRESS, mProgress, false, false, false);
            doRefreshProgress(ID_SECONDARY_PROGRESS, mSecondaryProgress,
                    false, false, false);
        }
    }

    public boolean getMirrorForRtl() {
        return mMirrorForRtl;
    }

    private void applyProgressTints() {
        if (mProgressDrawable != null && mProgressTintInfo != null) {
            applyPrimaryProgressTint();
            applyProgressBackgroundTint();
            applySecondaryProgressTint();
        }
    }

    private void applyPrimaryProgressTint() {
        if (mProgressTintInfo.mHasProgressTint
                || mProgressTintInfo.mHasProgressTintMode) {
            final Drawable target = getTintTarget(ID_PROGRESS, true);
            applyTint(target, mProgressTintInfo.mHasProgressTint,
                    mProgressTintInfo.mProgressTintList,
                    mProgressTintInfo.mHasProgressTintMode,
                    mProgressTintInfo.mProgressBlendMode);
        }
    }

    private void applyProgressBackgroundTint() {
        if (mProgressTintInfo.mHasProgressBackgroundTint
                || mProgressTintInfo.mHasProgressBackgroundTintMode) {
            final Drawable target = getTintTarget(ID_BACKGROUND, false);
            applyTint(target, mProgressTintInfo.mHasProgressBackgroundTint,
                    mProgressTintInfo.mProgressBackgroundTintList,
                    mProgressTintInfo.mHasProgressBackgroundTintMode,
                    mProgressTintInfo.mProgressBackgroundBlendMode);
        }
    }

    private void applySecondaryProgressTint() {
        if (mProgressTintInfo.mHasSecondaryProgressTint
                || mProgressTintInfo.mHasSecondaryProgressTintMode) {
            final Drawable target = getTintTarget(ID_SECONDARY_PROGRESS,
                    false);
            applyTint(target, mProgressTintInfo.mHasSecondaryProgressTint,
                    mProgressTintInfo.mSecondaryProgressTintList,
                    mProgressTintInfo.mHasSecondaryProgressTintMode,
                    mProgressTintInfo.mSecondaryProgressBlendMode);
        }
    }

    private void applyTint(Drawable target, boolean hasTint,
            ColorStateList tint, boolean hasMode, BlendMode blendMode) {
        if (target == null) {
            return;
        }
        if (hasTint) {
            target.setTintList(tint);
        }
        if (hasMode) {
            target.setTintBlendMode(blendMode);
        }
        if (target.isStateful()) {
            target.setState(getDrawableState());
        }
    }

    public void setProgressTintList(ColorStateList tint) {
        ensureTintInfo().mProgressTintList = tint;
        mProgressTintInfo.mHasProgressTint = true;
        if (mProgressDrawable != null) {
            applyPrimaryProgressTint();
        }
    }

    public ColorStateList getProgressTintList() {
        return mProgressTintInfo != null
                ? mProgressTintInfo.mProgressTintList : null;
    }

    public void setProgressTintMode(PorterDuff.Mode tintMode) {
        setProgressTintBlendMode(tintMode == null ? null
                : blendModeFromPorterDuff(tintMode));
    }

    public void setProgressTintBlendMode(BlendMode blendMode) {
        ensureTintInfo().mProgressBlendMode = blendMode;
        mProgressTintInfo.mHasProgressTintMode = true;
        if (mProgressDrawable != null) {
            applyPrimaryProgressTint();
        }
    }

    public PorterDuff.Mode getProgressTintMode() {
        BlendMode mode = getProgressTintBlendMode();
        return mode != null ? porterDuffModeFromBlend(mode) : null;
    }

    public BlendMode getProgressTintBlendMode() {
        return mProgressTintInfo != null
                ? mProgressTintInfo.mProgressBlendMode : null;
    }

    public void setProgressBackgroundTintList(ColorStateList tint) {
        ensureTintInfo().mProgressBackgroundTintList = tint;
        mProgressTintInfo.mHasProgressBackgroundTint = true;
        if (mProgressDrawable != null) {
            applyProgressBackgroundTint();
        }
    }

    public ColorStateList getProgressBackgroundTintList() {
        return mProgressTintInfo != null
                ? mProgressTintInfo.mProgressBackgroundTintList : null;
    }

    public void setProgressBackgroundTintMode(PorterDuff.Mode tintMode) {
        setProgressBackgroundTintBlendMode(tintMode == null ? null
                : blendModeFromPorterDuff(tintMode));
    }

    public void setProgressBackgroundTintBlendMode(BlendMode blendMode) {
        ensureTintInfo().mProgressBackgroundBlendMode = blendMode;
        mProgressTintInfo.mHasProgressBackgroundTintMode = true;
        if (mProgressDrawable != null) {
            applyProgressBackgroundTint();
        }
    }

    public PorterDuff.Mode getProgressBackgroundTintMode() {
        BlendMode mode = getProgressBackgroundTintBlendMode();
        return mode != null ? porterDuffModeFromBlend(mode) : null;
    }

    public BlendMode getProgressBackgroundTintBlendMode() {
        return mProgressTintInfo != null
                ? mProgressTintInfo.mProgressBackgroundBlendMode : null;
    }

    public void setSecondaryProgressTintList(ColorStateList tint) {
        ensureTintInfo().mSecondaryProgressTintList = tint;
        mProgressTintInfo.mHasSecondaryProgressTint = true;
        if (mProgressDrawable != null) {
            applySecondaryProgressTint();
        }
    }

    public ColorStateList getSecondaryProgressTintList() {
        return mProgressTintInfo != null
                ? mProgressTintInfo.mSecondaryProgressTintList : null;
    }

    public void setSecondaryProgressTintMode(PorterDuff.Mode tintMode) {
        setSecondaryProgressTintBlendMode(tintMode == null ? null
                : blendModeFromPorterDuff(tintMode));
    }

    public void setSecondaryProgressTintBlendMode(BlendMode blendMode) {
        ensureTintInfo().mSecondaryProgressBlendMode = blendMode;
        mProgressTintInfo.mHasSecondaryProgressTintMode = true;
        if (mProgressDrawable != null) {
            applySecondaryProgressTint();
        }
    }

    public PorterDuff.Mode getSecondaryProgressTintMode() {
        BlendMode mode = getSecondaryProgressTintBlendMode();
        return mode != null ? porterDuffModeFromBlend(mode) : null;
    }

    public BlendMode getSecondaryProgressTintBlendMode() {
        return mProgressTintInfo != null
                ? mProgressTintInfo.mSecondaryProgressBlendMode : null;
    }

    private Drawable getTintTarget(int layerId, boolean shouldFallback) {
        Drawable layer = null;
        Drawable d = mProgressDrawable;
        if (d != null) {
            mProgressDrawable = d.mutate();
            if (mProgressDrawable instanceof LayerDrawable) {
                layer = ((LayerDrawable) mProgressDrawable)
                        .findDrawableByLayerId(layerId);
            }
            if (shouldFallback && layer == null) {
                layer = mProgressDrawable;
            }
        }
        return layer;
    }

    public void setProgressDrawableTiled(Drawable d) {
        setProgressDrawable(d);
    }

    public Drawable getCurrentDrawable() {
        return mCurrentDrawable;
    }

    @Override
    protected boolean verifyDrawable(Drawable who) {
        return who == mProgressDrawable || who == mIndeterminateDrawable
                || super.verifyDrawable(who);
    }

    @Override
    public void jumpDrawablesToCurrentState() {
        super.jumpDrawablesToCurrentState();
        if (mProgressDrawable != null) {
            mProgressDrawable.jumpToCurrentState();
        }
        if (mIndeterminateDrawable != null) {
            mIndeterminateDrawable.jumpToCurrentState();
        }
    }

    @Override
    public void onResolveDrawables(int layoutDirection) {
        final Drawable d = mCurrentDrawable;
        if (d != null) {
            d.setLayoutDirection(layoutDirection);
        }
        if (mIndeterminateDrawable != null) {
            mIndeterminateDrawable.setLayoutDirection(layoutDirection);
        }
        if (mProgressDrawable != null) {
            mProgressDrawable.setLayoutDirection(layoutDirection);
        }
    }

    @Override
    public void postInvalidate() {
        if (!mNoInvalidate) {
            super.postInvalidate();
        }
    }

    private synchronized void doRefreshProgress(int id, int progress,
            boolean fromUser, boolean callBackToApp, boolean animate) {
        int range = mMax - mMin;
        final float scale = range > 0 ? (progress - mMin) / (float) range : 0;
        final boolean isPrimary = id == ID_PROGRESS;
        setVisualProgress(id, scale);
        if (isPrimary && callBackToApp) {
            onProgressRefresh(scale, fromUser, progress);
        }
    }

    void onProgressRefresh(float scale, boolean fromUser, int progress) {
    }

    private void setVisualProgress(int id, float progress) {
        Drawable d = mCurrentDrawable;
        if (d instanceof LayerDrawable) {
            d = ((LayerDrawable) d).findDrawableByLayerId(id);
            if (d == null) {
                d = mCurrentDrawable;
            }
        }
        if (d != null) {
            final int level = (int) (progress * MAX_LEVEL);
            d.setLevel(level);
        } else {
            invalidate();
        }
        onVisualProgressChanged(id, progress);
    }

    void onVisualProgressChanged(int id, float progress) {
    }

    private synchronized void refreshProgress(int id, int progress,
            boolean fromUser, boolean animate) {
        doRefreshProgress(id, progress, fromUser, true, animate);
    }

    public synchronized void setProgress(int progress) {
        setProgressInternal(progress, false, false);
    }

    public void setProgress(int progress, boolean animate) {
        setProgressInternal(progress, false, animate);
    }

    synchronized boolean setProgressInternal(int progress, boolean fromUser,
            boolean animate) {
        if (mIndeterminate) {
            return false;
        }
        progress = Math.max(mMin, Math.min(mMax, progress));
        if (progress == mProgress) {
            return false;
        }
        mProgress = progress;
        refreshProgress(ID_PROGRESS, mProgress, fromUser, animate);
        return true;
    }

    public synchronized void setSecondaryProgress(int secondaryProgress) {
        if (mIndeterminate) {
            return;
        }
        if (secondaryProgress < mMin) {
            secondaryProgress = mMin;
        }
        if (secondaryProgress > mMax) {
            secondaryProgress = mMax;
        }
        if (secondaryProgress != mSecondaryProgress) {
            mSecondaryProgress = secondaryProgress;
            refreshProgress(ID_SECONDARY_PROGRESS, mSecondaryProgress, false,
                    false);
        }
    }

    public synchronized int getProgress() {
        return mIndeterminate ? 0 : mProgress;
    }

    public synchronized int getSecondaryProgress() {
        return mIndeterminate ? 0 : mSecondaryProgress;
    }

    public synchronized int getMin() {
        return mMin;
    }

    public synchronized int getMax() {
        return mMax;
    }

    public synchronized void setMin(int min) {
        if (mMaxInitialized && min > mMax) {
            min = mMax;
        }
        mMinInitialized = true;
        if (mMaxInitialized && min != mMin) {
            mMin = min;
            postInvalidate();
            if (mProgress < min) {
                mProgress = min;
            }
            refreshProgress(ID_PROGRESS, mProgress, false, false);
        } else {
            mMin = min;
        }
    }

    public synchronized void setMax(int max) {
        if (mMinInitialized && max < mMin) {
            max = mMin;
        }
        mMaxInitialized = true;
        if (mMinInitialized && max != mMax) {
            mMax = max;
            postInvalidate();
            if (mProgress > max) {
                mProgress = max;
            }
            refreshProgress(ID_PROGRESS, mProgress, false, false);
        } else {
            mMax = max;
        }
    }

    public synchronized final void incrementProgressBy(int diff) {
        setProgress(mProgress + diff);
    }

    public synchronized final void incrementSecondaryProgressBy(int diff) {
        setSecondaryProgress(mSecondaryProgress + diff);
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (mCurrentDrawable != null) {
            mCurrentDrawable.setVisible(isVisible, false);
        }
    }

    @Override
    public void invalidateDrawable(Drawable dr) {
        if (!mInDrawing) {
            if (verifyDrawable(dr)) {
                final Rect dirty = dr.getBounds();
                final int scrollX = mScrollX + mPaddingLeft;
                final int scrollY = mScrollY + mPaddingTop;
                invalidate(dirty.left + scrollX, dirty.top + scrollY,
                        dirty.right + scrollX, dirty.bottom + scrollY);
            } else {
                super.invalidateDrawable(dr);
            }
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        updateDrawableBounds(w, h);
    }

    private void updateDrawableBounds(int w, int h) {
        w -= mPaddingRight + mPaddingLeft;
        h -= mPaddingTop + mPaddingBottom;

        int right = w;
        int bottom = h;
        int top = 0;
        int left = 0;

        if (mIndeterminateDrawable != null) {
            if (mOnlyIndeterminate) {
                final int intrinsicWidth = mIndeterminateDrawable
                        .getIntrinsicWidth();
                final int intrinsicHeight = mIndeterminateDrawable
                        .getIntrinsicHeight();
                if (intrinsicWidth > 0 && intrinsicHeight > 0 && h != 0) {
                    final float intrinsicAspect = (float) intrinsicWidth
                            / intrinsicHeight;
                    final float boundAspect = (float) w / h;
                    if (intrinsicAspect != boundAspect) {
                        if (boundAspect > intrinsicAspect) {
                            final int width = (int) (h * intrinsicAspect);
                            left = (w - width) / 2;
                            right = left + width;
                        } else {
                            final int height = (int) (w
                                    * (1 / intrinsicAspect));
                            top = (h - height) / 2;
                            bottom = top + height;
                        }
                    }
                }
            }
            if (isLayoutRtl() && mMirrorForRtl) {
                int tempLeft = left;
                left = w - right;
                right = w - tempLeft;
            }
            mIndeterminateDrawable.setBounds(left, top, right, bottom);
        }

        if (mProgressDrawable != null) {
            mProgressDrawable.setBounds(0, 0, right, bottom);
        }
    }

    @Override
    protected synchronized void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawTrack(canvas);
    }

    void drawTrack(Canvas canvas) {
        final Drawable d = mCurrentDrawable;
        if (d != null) {
            final int saveCount = canvas.save();
            if (isLayoutRtl() && mMirrorForRtl) {
                canvas.translate(getWidth() - mPaddingRight, mPaddingTop);
                canvas.scale(-1.0f, 1.0f);
            } else {
                canvas.translate(mPaddingLeft, mPaddingTop);
            }
            d.draw(canvas);
            canvas.restoreToCount(saveCount);
        }
    }

    @Override
    protected synchronized void onMeasure(int widthMeasureSpec,
            int heightMeasureSpec) {
        int dw = 0;
        int dh = 0;

        final Drawable d = mCurrentDrawable;
        if (d != null) {
            dw = Math.max(mMinWidth, Math.min(mMaxWidth, d.getIntrinsicWidth()));
            dh = Math.max(mMinHeight,
                    Math.min(mMaxHeight, d.getIntrinsicHeight()));
        }

        updateDrawableState();

        dw += mPaddingLeft + mPaddingRight;
        dh += mPaddingTop + mPaddingBottom;

        setMeasuredDimension(resolveSizeAndState(dw, widthMeasureSpec, 0),
                resolveSizeAndState(dh, heightMeasureSpec, 0));
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        updateDrawableState();
    }

    private void updateDrawableState() {
        final int[] state = getDrawableState();
        boolean changed = false;

        final Drawable progressDrawable = mProgressDrawable;
        if (progressDrawable != null && progressDrawable.isStateful()) {
            changed |= progressDrawable.setState(state);
        }
        final Drawable indeterminateDrawable = mIndeterminateDrawable;
        if (indeterminateDrawable != null && indeterminateDrawable.isStateful()) {
            changed |= indeterminateDrawable.setState(state);
        }
        if (changed) {
            invalidate();
        }
    }

    @Override
    public void drawableHotspotChanged(float x, float y) {
        super.drawableHotspotChanged(x, y);
        if (mProgressDrawable != null) {
            mProgressDrawable.setHotspot(x, y);
        }
        if (mIndeterminateDrawable != null) {
            mIndeterminateDrawable.setHotspot(x, y);
        }
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return ProgressBar.class.getName();
    }

    public boolean isAnimating() {
        return isIndeterminate() && getWindowVisibility() == VISIBLE
                && isShown();
    }

    static BlendMode blendModeFromPorterDuff(PorterDuff.Mode mode) {
        if (mode == null) {
            return null;
        }
        if (mode == PorterDuff.Mode.ADD) {
            return BlendMode.PLUS;
        }
        try {
            return BlendMode.valueOf(mode.name());
        } catch (IllegalArgumentException unsupported) {
            return BlendMode.SRC_IN;
        }
    }

    static PorterDuff.Mode porterDuffModeFromBlend(BlendMode mode) {
        if (mode == null) {
            return null;
        }
        if (mode == BlendMode.PLUS) {
            return PorterDuff.Mode.ADD;
        }
        try {
            return PorterDuff.Mode.valueOf(mode.name());
        } catch (IllegalArgumentException unsupported) {
            return PorterDuff.Mode.SRC_IN;
        }
    }

    static BlendMode blendModeFromAttr(int value) {
        switch (value) {
            case 0:
                return BlendMode.CLEAR;
            case 1:
                return BlendMode.SRC;
            case 2:
                return BlendMode.DST;
            case 3:
                return BlendMode.SRC_OVER;
            case 4:
                return BlendMode.DST_OVER;
            case 5:
                return BlendMode.SRC_IN;
            case 6:
                return BlendMode.DST_IN;
            case 7:
                return BlendMode.SRC_OUT;
            case 8:
                return BlendMode.DST_OUT;
            case 9:
                return BlendMode.SRC_ATOP;
            case 10:
                return BlendMode.DST_ATOP;
            case 11:
                return BlendMode.XOR;
            case 12:
                return BlendMode.PLUS;
            case 13:
                return BlendMode.MODULATE;
            case 14:
                return BlendMode.SCREEN;
            case 15:
                return BlendMode.OVERLAY;
            case 16:
                return BlendMode.DARKEN;
            case 17:
                return BlendMode.LIGHTEN;
            case 18:
                return BlendMode.COLOR_DODGE;
            case 19:
                return BlendMode.COLOR_BURN;
            case 20:
                return BlendMode.HARD_LIGHT;
            case 21:
                return BlendMode.SOFT_LIGHT;
            case 22:
                return BlendMode.DIFFERENCE;
            case 23:
                return BlendMode.EXCLUSION;
            case 24:
                return BlendMode.MULTIPLY;
            case 25:
                return BlendMode.HUE;
            case 26:
                return BlendMode.SATURATION;
            case 27:
                return BlendMode.COLOR;
            case 28:
                return BlendMode.LUMINOSITY;
            default:
                return null;
        }
    }
}
