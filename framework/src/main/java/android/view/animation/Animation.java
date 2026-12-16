package android.view.animation;

import android.content.Context;
import android.os.SystemClock;
import android.util.AttributeSet;

/** Timed legacy view animation, following AOSP Animation's core contract. */
public class Animation implements Cloneable {

    public static final int ABSOLUTE = 0;
    public static final int INFINITE = -1;
    public static final int RELATIVE_TO_PARENT = 2;
    public static final int RELATIVE_TO_SELF = 1;
    public static final int RESTART = 1;
    public static final int REVERSE = 2;
    public static final int START_ON_FIRST_FRAME = -1;
    public static final int ZORDER_BOTTOM = -1;
    public static final int ZORDER_NORMAL = 0;
    public static final int ZORDER_TOP = 1;

    private long mStartTime = START_ON_FIRST_FRAME;
    private long mStartOffset;
    private long mDuration;
    private float mScaleFactor = 1.0f;
    private boolean mFillBefore = true;
    private boolean mFillAfter;
    private boolean mFillEnabled;
    private int mRepeatCount;
    private int mRepeatMode = RESTART;
    private int mRepeated;
    private boolean mStarted;
    private boolean mEnded;
    private boolean mInitialized;
    private Interpolator mInterpolator;
    private AnimationListener mListener;

    public Animation() {
    }

    /** Subclasses parse their own XML attributes; base timing uses defaults. */
    public Animation(Context arg0, AttributeSet arg1) {
    }

    /** AOSP base transformation: identity. */
    protected void applyTransformation(float arg0, Transformation arg1) {
    }

    public void cancel() {
        if (mStarted && !mEnded) {
            mEnded = true;
            fireEnd();
        }
    }

    /**
     * AOSP Animation.detach: called by the animating view when it is torn
     * down. Like cancel, it only ends an animation that actually started.
     */
    public void detach() {
        if (mStarted && !mEnded) {
            mEnded = true;
            fireEnd();
        }
    }

    @Override
    protected Animation clone() {
        try {
            return (Animation) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public long computeDurationHint() {
        return (mStartOffset + mDuration) * (mRepeatCount + 1);
    }

    protected void ensureInterpolator() {
        if (mInterpolator == null) {
            mInterpolator = new AccelerateDecelerateInterpolator();
        }
    }

    protected void finalize() {
        // AOSP releases a native finalizer; this implementation has none.
    }

    public int getBackdropColor() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->getBackdropColor()I");
    }

    public int getBackgroundColor() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->getBackgroundColor()I");
    }

    public boolean getDetachWallpaper() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->getDetachWallpaper()Z");
    }

    public long getDuration() {
        return mDuration;
    }

    public boolean getFillAfter() {
        return mFillAfter;
    }

    public boolean getFillBefore() {
        return mFillBefore;
    }

    public Interpolator getInterpolator() {
        return mInterpolator;
    }

    public int getRepeatCount() {
        return mRepeatCount;
    }

    public int getRepeatMode() {
        return mRepeatMode;
    }

    protected float getScaleFactor() {
        return mScaleFactor;
    }

    public boolean getShowBackdrop() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->getShowBackdrop()Z");
    }

    public long getStartOffset() {
        return mStartOffset;
    }

    public long getStartTime() {
        return mStartTime;
    }

    /**
     * AOSP frame evaluation: START_ON_FIRST_FRAME adopts the first drawing
     * time, start offsets hold the initial value, repeat cycles optionally
     * reverse, and the terminal frame applies 100% before returning false.
     */
    public boolean getTransformation(long arg0, Transformation arg1) {
        if (mEnded) {
            if (mFillAfter) {
                applyInterpolated(1.0f, arg1);
            }
            return false;
        }
        if (mStartTime == START_ON_FIRST_FRAME) {
            mStartTime = arg0;
        }
        if (!mStarted) {
            mStarted = true;
            if (mListener != null) {
                mListener.onAnimationStart(this);
            }
        }
        long elapsed = arg0 - mStartTime - mStartOffset;
        if (elapsed < 0) {
            if (mFillBefore) {
                applyTransformation(0.0f, arg1);
            }
            return true;
        }
        if (mDuration == 0) {
            applyTransformation(1.0f, arg1);
            mEnded = true;
            fireEnd();
            return false;
        }
        long cycle = elapsed / mDuration;
        boolean repeating = cycle > 0
                && (mRepeatCount == INFINITE || cycle <= mRepeatCount);
        if (repeating) {
            fireRepeat((int) cycle);
            float normalized = (elapsed % mDuration) / (float) mDuration;
            if (mRepeatMode == REVERSE && (cycle & 1) != 0) {
                normalized = 1.0f - normalized;
            }
            applyInterpolated(normalized, arg1);
            return true;
        }
        float normalized = Math.min(1.0f, elapsed / (float) mDuration);
        applyInterpolated(normalized, arg1);
        if (elapsed >= mDuration) {
            mEnded = true;
            fireEnd();
            return false;
        }
        return true;
    }

    /** AOSP scale-aware overload used by layout animations. */
    public boolean getTransformation(long arg0, Transformation arg1, float arg2) {
        mScaleFactor = arg2;
        return getTransformation(arg0, arg1);
    }

    public int getZAdjustment() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->getZAdjustment()I");
    }

    public boolean hasEnded() {
        return mEnded;
    }

    public boolean hasStarted() {
        return mStarted;
    }

    /** Stores view/parent dimensions for subclass pivot resolution. */
    public void initialize(int arg0, int arg1, int arg2, int arg3) {
        mInitialized = true;
    }

    public boolean isFillEnabled() {
        return mFillEnabled;
    }

    public boolean isInitialized() {
        return mInitialized;
    }

    /** Resets playback state, preserving the configured timing properties. */
    public void reset() {
        mStartTime = START_ON_FIRST_FRAME;
        mStarted = false;
        mEnded = false;
        mRepeated = 0;
        mInitialized = false;
    }

    /** AOSP absolute/self/parent dimension resolution. */
    protected float resolveSize(int arg0, float arg1, int arg2, int arg3) {
        switch (arg0) {
            case ABSOLUTE:
                return arg1;
            case RELATIVE_TO_SELF:
                return arg1 * arg2;
            case RELATIVE_TO_PARENT:
                return arg1 * arg3;
            default:
                return arg1;
        }
    }

    public void restrictDuration(long arg0) {
        if (mStartOffset > arg0) {
            mStartOffset = 0;
            mDuration = 0;
            mRepeatCount = 0;
            return;
        }
        long maximum = arg0 - mStartOffset;
        if (mDuration > maximum) {
            mDuration = maximum;
        }
        if (mDuration == 0) {
            mRepeatCount = 0;
        }
    }

    public void scaleCurrentDuration(float arg0) {
        mDuration = (long) (mDuration * arg0);
    }

    public void setAnimationListener(Animation.AnimationListener arg0) {
        mListener = arg0;
    }

    public void setBackdropColor(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->setBackdropColor(I)V");
    }

    public void setBackgroundColor(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->setBackgroundColor(I)V");
    }

    public void setDetachWallpaper(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->setDetachWallpaper(Z)V");
    }

    public void setDuration(long arg0) {
        if (arg0 < 0) {
            throw new IllegalArgumentException("duration cannot be negative");
        }
        mDuration = arg0;
    }

    public void setFillAfter(boolean arg0) {
        mFillAfter = arg0;
    }

    public void setFillBefore(boolean arg0) {
        mFillBefore = arg0;
    }

    public void setFillEnabled(boolean arg0) {
        mFillEnabled = arg0;
    }

    public void setInterpolator(Context arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->setInterpolator(Landroid/content/Context;I)V");
    }

    public void setInterpolator(Interpolator arg0) {
        mInterpolator = arg0;
    }

    public void setRepeatCount(int arg0) {
        mRepeatCount = arg0;
    }

    public void setRepeatMode(int arg0) {
        mRepeatMode = arg0;
    }

    public void setShowBackdrop(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->setShowBackdrop(Z)V");
    }

    public void setStartOffset(long arg0) {
        if (arg0 < 0) {
            throw new IllegalArgumentException("start offset cannot be negative");
        }
        mStartOffset = arg0;
    }

    public void setStartTime(long arg0) {
        mStartTime = arg0;
        mStarted = false;
        mEnded = false;
        mRepeated = 0;
    }

    public void setZAdjustment(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/animation/Animation;->setZAdjustment(I)V");
    }

    /** AOSP start: adopt the first frame's drawing time. */
    public void start() {
        setStartTime(START_ON_FIRST_FRAME);
    }

    /** AOSP startNow: begin at the current uptime. */
    public void startNow() {
        setStartTime(SystemClock.uptimeMillis());
    }

    public boolean willChangeBounds() {
        return false;
    }

    public boolean willChangeTransformationMatrix() {
        return true;
    }

    private void applyInterpolated(float normalized, Transformation out) {
        ensureInterpolator();
        float value = mFillEnabled ? normalized
                : Math.max(0.0f, Math.min(1.0f, normalized));
        applyTransformation(mInterpolator.getInterpolation(value), out);
    }

    private void fireRepeat(int cycle) {
        if (cycle <= mRepeated) {
            return;
        }
        int previous = mRepeated;
        mRepeated = cycle;
        if (mListener != null) {
            for (int repeat = previous; repeat < cycle; repeat++) {
                mListener.onAnimationRepeat(this);
            }
        }
    }

    private void fireEnd() {
        if (mListener != null) {
            mListener.onAnimationEnd(this);
        }
    }

    public static interface AnimationListener {

        public abstract void onAnimationEnd(Animation arg0);

        public abstract void onAnimationRepeat(Animation arg0);

        public abstract void onAnimationStart(Animation arg0);
    }
}
