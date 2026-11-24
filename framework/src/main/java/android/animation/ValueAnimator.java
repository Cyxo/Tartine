package android.animation;

import android.view.Choreographer;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import java.util.ArrayList;
import java.util.List;

    public class ValueAnimator extends Animator {

    public static final int INFINITE = -1;
    public static final int RESTART = 1;
    public static final int REVERSE = 2;

    /** AOSP ValueAnimator.DEFAULT_DURATION. */
    private static final long DEFAULT_DURATION = 300L;
    private static final long NANOS_PER_MILLI = 1000000L;

    /** AOSP ValueAnimator.sDefaultInterpolator. */
    private static final TimeInterpolator sDefaultInterpolator =
            new AccelerateDecelerateInterpolator();

    /** AOSP ValueAnimator.mInterpolator (defaults to sDefaultInterpolator). */
    private TimeInterpolator mInterpolator = sDefaultInterpolator;
    private final List<ValueAnimator.AnimatorUpdateListener> mUpdateListeners =
            new ArrayList<>();
    private final Choreographer.FrameCallback mFrameCallback = this::doFrame;
    private ArrayList<Animator.AnimatorListener> mListeners;
    private Choreographer mChoreographer;
    private float[] mFloatValues;
    private Float mAnimatedValue;
    private float mAnimatedFraction;
    private long mDuration = DEFAULT_DURATION;
    private long mStartTimeNanos;
    private long mCurrentPlayTime;
    private boolean mRunning;
    private boolean mStarted;

    /** AOSP ValueAnimator(): an empty constructor over the default state. */
    public ValueAnimator() {
    }

    /** AOSP Animator.addListener: listeners persist across animation runs. */
    @Override
    public void addListener(Animator.AnimatorListener listener) {
        if (mListeners == null) {
            mListeners = new ArrayList<>();
        }
        mListeners.add(listener);
    }

    public void addUpdateListener(ValueAnimator.AnimatorUpdateListener listener) {
        mUpdateListeners.add(listener);
    }

    public static boolean areAnimatorsEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->areAnimatorsEnabled()Z");
    }

    /** AOSP ValueAnimator.cancel: cancel callbacks precede end callbacks. */
    @Override
    public void cancel() {
        if (!mStarted) {
            return;
        }
        stopFrames();
        notifyListeners(true);
        notifyListeners(false);
    }

    public ValueAnimator clone() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->clone()Landroid/animation/ValueAnimator;");
    }

    /** AOSP ValueAnimator.end: land on the final value and finish. */
    @Override
    public void end() {
        if (!mStarted) {
            mStarted = true;
            notifyStartListeners();
        }
        mCurrentPlayTime = mDuration;
        animateToFraction(1f);
        stopFrames();
        notifyListeners(false);
    }

    public float getAnimatedFraction() {
        return mAnimatedFraction;
    }

    public Object getAnimatedValue() {
        return mAnimatedValue;
    }

    public Object getAnimatedValue(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->getAnimatedValue(Ljava/lang/String;)Ljava/lang/Object;");
    }

    public long getCurrentPlayTime() {
        return mCurrentPlayTime;
    }

    @Override
    public long getDuration() {
        return mDuration;
    }

    public static float getDurationScale() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->getDurationScale()F");
    }

    public static long getFrameDelay() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->getFrameDelay()J");
    }

    /** AOSP ValueAnimator.getInterpolator. */
    @Override
    public TimeInterpolator getInterpolator() {
        return mInterpolator;
    }

    public int getRepeatCount() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->getRepeatCount()I");
    }

    public int getRepeatMode() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->getRepeatMode()I");
    }

    public long getStartDelay() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->getStartDelay()J");
    }

    public long getTotalDuration() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->getTotalDuration()J");
    }

    public PropertyValuesHolder[] getValues() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->getValues()[Landroid/animation/PropertyValuesHolder;");
    }

    @Override
    public boolean isRunning() {
        return mRunning;
    }

    @Override
    public boolean isStarted() {
        return mStarted;
    }

    public static ValueAnimator ofArgb(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->ofArgb([I)Landroid/animation/ValueAnimator;");
    }

    /** AOSP ValueAnimator.ofFloat over this port's float evaluator. */
    public static ValueAnimator ofFloat(float[] values) {
        ValueAnimator animator = new ValueAnimator();
        animator.setFloatValues(values);
        return animator;
    }

    public static ValueAnimator ofInt(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->ofInt([I)Landroid/animation/ValueAnimator;");
    }

    public static ValueAnimator ofObject(TypeEvaluator arg0, Object[] arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->ofObject(Landroid/animation/TypeEvaluator;[Ljava/lang/Object;)Landroid/animation/ValueAnimator;");
    }

    public static ValueAnimator ofPropertyValuesHolder(PropertyValuesHolder[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->ofPropertyValuesHolder([Landroid/animation/PropertyValuesHolder;)Landroid/animation/ValueAnimator;");
    }

    public void pause() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->pause()V");
    }

    public static boolean registerDurationScaleChangeListener(ValueAnimator.DurationScaleChangeListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->registerDurationScaleChangeListener(Landroid/animation/ValueAnimator$DurationScaleChangeListener;)Z");
    }

    @Override
    public ArrayList<Animator.AnimatorListener> getListeners() {
        return mListeners == null ? null : new ArrayList<>(mListeners);
    }

    @Override
    public void removeAllListeners() {
        mListeners = null;
    }

    @Override
    public void removeListener(Animator.AnimatorListener listener) {
        if (mListeners != null) {
            mListeners.remove(listener);
        }
    }

    public void removeAllUpdateListeners() {
        mUpdateListeners.clear();
    }

    public void removeUpdateListener(ValueAnimator.AnimatorUpdateListener listener) {
        mUpdateListeners.remove(listener);
    }

    public void resume() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->resume()V");
    }

    public void reverse() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->reverse()V");
    }

    public void setCurrentFraction(float arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setCurrentFraction(F)V");
    }

    public void setCurrentPlayTime(long arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setCurrentPlayTime(J)V");
    }

    @Override
    public ValueAnimator setDuration(long duration) {
        if (duration < 0) {
            throw new IllegalArgumentException(
                    "Animators cannot have negative duration: " + duration);
        }
        mDuration = duration;
        return this;
    }

    public void setEvaluator(TypeEvaluator arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setEvaluator(Landroid/animation/TypeEvaluator;)V");
    }

    /** AOSP ValueAnimator.setFloatValues: retain a private endpoint snapshot. */
    public void setFloatValues(float[] values) {
        mFloatValues = values.clone();
    }

    public static void setFrameDelay(long arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setFrameDelay(J)V");
    }

    public void setIntValues(int[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setIntValues([I)V");
    }

    /**
     * AOSP ValueAnimator.setInterpolator: store the caller's curve, or the
     * linear curve when null.
     */
    @Override
    public void setInterpolator(TimeInterpolator arg0) {
        if (arg0 != null) {
            mInterpolator = arg0;
        } else {
            mInterpolator = new LinearInterpolator();
        }
    }

    public void setObjectValues(Object[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setObjectValues([Ljava/lang/Object;)V");
    }

    public void setRepeatCount(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setRepeatCount(I)V");
    }

    public void setRepeatMode(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setRepeatMode(I)V");
    }

    public void setStartDelay(long arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setStartDelay(J)V");
    }

    public void setValues(PropertyValuesHolder[] arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->setValues([Landroid/animation/PropertyValuesHolder;)V");
    }

    /**
     * AOSP ValueAnimator.start: notify start synchronously, then let the
     * Choreographer supply every animation frame, including the final one.
     */
    @Override
    public void start() {
        if (mChoreographer != null) {
            mChoreographer.removeFrameCallback(mFrameCallback);
        }
        mChoreographer = Choreographer.getInstance();
        mStarted = true;
        mRunning = true;
        mStartTimeNanos = Long.MIN_VALUE;
        mCurrentPlayTime = 0;
        mAnimatedFraction = 0f;
        mAnimatedValue = mFloatValues == null || mFloatValues.length == 0
                ? null : mFloatValues[0];
        notifyStartListeners();
        mChoreographer.postFrameCallback(mFrameCallback);
    }

    private void doFrame(long frameTimeNanos) {
        if (!mRunning) {
            return;
        }
        if (mStartTimeNanos == Long.MIN_VALUE) {
            mStartTimeNanos = frameTimeNanos;
        }
        long elapsed = Math.max(0,
                (frameTimeNanos - mStartTimeNanos) / NANOS_PER_MILLI);
        mCurrentPlayTime = Math.min(elapsed, mDuration);
        float fraction = mDuration == 0 ? 1f
                : Math.min(1f, (float) elapsed / (float) mDuration);
        animateToFraction(fraction);
        if (!mRunning) {
            return;
        }
        if (fraction >= 1f) {
            stopFrames();
            notifyListeners(false);
        } else {
            mChoreographer.postFrameCallback(mFrameCallback);
        }
    }

    /** Applies the interpolator, evaluates the floats, then pulses listeners. */
    private void animateToFraction(float fraction) {
        mAnimatedFraction = fraction;
        float interpolated = mInterpolator.getInterpolation(fraction);
        if (mFloatValues == null || mFloatValues.length == 0) {
            mAnimatedValue = null;
        } else if (mFloatValues.length == 1) {
            mAnimatedValue = mFloatValues[0];
        } else {
            float position = interpolated * (mFloatValues.length - 1);
            int index = Math.min((int) position, mFloatValues.length - 2);
            float localFraction = position - index;
            float from = mFloatValues[index];
            mAnimatedValue = from
                    + (mFloatValues[index + 1] - from) * localFraction;
        }
        List<ValueAnimator.AnimatorUpdateListener> listeners =
                new ArrayList<>(mUpdateListeners);
        for (ValueAnimator.AnimatorUpdateListener listener : listeners) {
            listener.onAnimationUpdate(this);
        }
    }

    private void stopFrames() {
        mRunning = false;
        mStarted = false;
        if (mChoreographer != null) {
            mChoreographer.removeFrameCallback(mFrameCallback);
        }
    }

    private void notifyStartListeners() {
        if (mListeners == null) {
            return;
        }
        for (Animator.AnimatorListener listener :
                new ArrayList<>(mListeners)) {
            listener.onAnimationStart(this);
        }
    }

    /** Sends either the cancel phase ({@code true}) or the end phase. */
    private void notifyListeners(boolean cancel) {
        if (mListeners == null) {
            return;
        }
        for (Animator.AnimatorListener listener :
                new ArrayList<>(mListeners)) {
            if (cancel) {
                listener.onAnimationCancel(this);
            } else {
                listener.onAnimationEnd(this);
            }
        }
    }

    public String toString() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->toString()Ljava/lang/String;");
    }

    public static boolean unregisterDurationScaleChangeListener(ValueAnimator.DurationScaleChangeListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/animation/ValueAnimator;->unregisterDurationScaleChangeListener(Landroid/animation/ValueAnimator$DurationScaleChangeListener;)Z");
    }
        public static interface AnimatorUpdateListener {

        public abstract void onAnimationUpdate(ValueAnimator arg0);
        }
        public static interface DurationScaleChangeListener {

        public abstract void onChanged(float arg0);
        }
    }
