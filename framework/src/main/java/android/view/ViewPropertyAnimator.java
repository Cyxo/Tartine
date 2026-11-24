package android.view;

import android.animation.Animator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.view.animation.AccelerateDecelerateInterpolator;

/**
 * Desktop mapping (Tartine) of AOSP
 * {@code core/java/android/view/ViewPropertyAnimator.java}.
 *
 * <p>The device class batches the fluent calls into a {@code ValueAnimator}
 * per {@code start()} and lets the RenderThread drive the frames. The desktop
 * has no RenderThread, so this port keeps the same observable contract over
 * the shell's {@link Choreographer}: the fluent setters only record pending
 * targets, {@link #start()} turns them into a from/to batch, fires
 * {@code onAnimationStart} synchronously and posts one frame callback; each
 * pumped frame interpolates, writes the view properties and re-posts until the
 * duration elapses, then fires {@code onAnimationEnd}. {@link #cancel()}
 * follows {@code ValueAnimator.cancel()}: {@code onAnimationCancel} then
 * {@code onAnimationEnd}, and a registered end action is dropped rather than
 * run.
 *
 * <p>Kept contract details that callers depend on:
 * <ul>
 *   <li>{@code View.animate()} hands out one cached animator per view, so a
 *       later {@code cancel()} reaches the animation an earlier fluent chain
 *       started (this is how RecyclerView's DefaultItemAnimator ends item
 *       animations).</li>
 *   <li>The listener receives the classic one-argument callbacks, matching
 *       AOSP's internal {@code AnimatorEventListener}; that is what makes an
 *       {@code AnimatorListenerAdapter} subclass that overrides only
 *       {@code onAnimationEnd(Animator)} fire.</li>
 *   <li>The fluent setters snapshot the from value when they are called and
 *       the {@code *By} variants add their delta to it, exactly like AOSP's
 *       {@code animateProperty}/{@code animatePropertyBy}.</li>
 * </ul>
 *
 * <p>{@link #setUpdateListener} and {@link #withLayer} stay named gaps: the
 * shell has no per-frame update-listener channel or compositing layers yet.
 */
public class ViewPropertyAnimator {

    /** AOSP ValueAnimator.DEFAULT_DURATION, used until setDuration. */
    private static final long DEFAULT_DURATION = 300L;
    private static final long NANOS_PER_MILLI = 1000000L;

    private static final int PROPERTY_COUNT = 12;
    private static final int ALPHA = 0;
    private static final int TRANSLATION_X = 1;
    private static final int TRANSLATION_Y = 2;
    private static final int TRANSLATION_Z = 3;
    private static final int SCALE_X = 4;
    private static final int SCALE_Y = 5;
    private static final int ROTATION = 6;
    private static final int ROTATION_X = 7;
    private static final int ROTATION_Y = 8;
    private static final int X = 9;
    private static final int Y = 10;
    private static final int Z = 11;

    private final View mView;
    private final float[] mPendingFrom = new float[PROPERTY_COUNT];
    private final float[] mPendingTo = new float[PROPERTY_COUNT];
    private final boolean[] mPendingSet = new boolean[PROPERTY_COUNT];

    private long mDuration = DEFAULT_DURATION;
    private long mStartDelay;
    private TimeInterpolator mInterpolator = new AccelerateDecelerateInterpolator();
    private Animator.AnimatorListener mListener;
    private Runnable mPendingStartAction;
    private Runnable mPendingEndAction;
    private RunningAnimation mRunning;

    ViewPropertyAnimator(View view) {
        mView = view;
    }

    public ViewPropertyAnimator alpha(float value) {
        return animateProperty(ALPHA, value);
    }

    public ViewPropertyAnimator alphaBy(float value) {
        return animatePropertyBy(ALPHA, value);
    }

    public ViewPropertyAnimator translationX(float value) {
        return animateProperty(TRANSLATION_X, value);
    }

    public ViewPropertyAnimator translationXBy(float value) {
        return animatePropertyBy(TRANSLATION_X, value);
    }

    public ViewPropertyAnimator translationY(float value) {
        return animateProperty(TRANSLATION_Y, value);
    }

    public ViewPropertyAnimator translationYBy(float value) {
        return animatePropertyBy(TRANSLATION_Y, value);
    }

    public ViewPropertyAnimator translationZ(float value) {
        return animateProperty(TRANSLATION_Z, value);
    }

    public ViewPropertyAnimator translationZBy(float value) {
        return animatePropertyBy(TRANSLATION_Z, value);
    }

    public ViewPropertyAnimator scaleX(float value) {
        return animateProperty(SCALE_X, value);
    }

    public ViewPropertyAnimator scaleXBy(float value) {
        return animatePropertyBy(SCALE_X, value);
    }

    public ViewPropertyAnimator scaleY(float value) {
        return animateProperty(SCALE_Y, value);
    }

    public ViewPropertyAnimator scaleYBy(float value) {
        return animatePropertyBy(SCALE_Y, value);
    }

    public ViewPropertyAnimator rotation(float value) {
        return animateProperty(ROTATION, value);
    }

    public ViewPropertyAnimator rotationBy(float value) {
        return animatePropertyBy(ROTATION, value);
    }

    public ViewPropertyAnimator rotationX(float value) {
        return animateProperty(ROTATION_X, value);
    }

    public ViewPropertyAnimator rotationXBy(float value) {
        return animatePropertyBy(ROTATION_X, value);
    }

    public ViewPropertyAnimator rotationY(float value) {
        return animateProperty(ROTATION_Y, value);
    }

    public ViewPropertyAnimator rotationYBy(float value) {
        return animatePropertyBy(ROTATION_Y, value);
    }

    public ViewPropertyAnimator x(float value) {
        return animateProperty(X, value);
    }

    public ViewPropertyAnimator xBy(float value) {
        return animatePropertyBy(X, value);
    }

    public ViewPropertyAnimator y(float value) {
        return animateProperty(Y, value);
    }

    public ViewPropertyAnimator yBy(float value) {
        return animatePropertyBy(Y, value);
    }

    public ViewPropertyAnimator z(float value) {
        return animateProperty(Z, value);
    }

    public ViewPropertyAnimator zBy(float value) {
        return animatePropertyBy(Z, value);
    }

    public ViewPropertyAnimator setDuration(long duration) {
        if (duration < 0) {
            throw new IllegalArgumentException(
                    "Animators cannot have negative duration: " + duration);
        }
        mDuration = duration;
        return this;
    }

    public long getDuration() {
        return mDuration;
    }

    public ViewPropertyAnimator setStartDelay(long startDelay) {
        if (startDelay < 0) {
            throw new IllegalArgumentException(
                    "Animators cannot have negative start delay: " + startDelay);
        }
        mStartDelay = startDelay;
        return this;
    }

    public long getStartDelay() {
        return mStartDelay;
    }

    public ViewPropertyAnimator setInterpolator(TimeInterpolator interpolator) {
        mInterpolator = interpolator;
        return this;
    }

    public TimeInterpolator getInterpolator() {
        return mInterpolator;
    }

    public ViewPropertyAnimator setListener(Animator.AnimatorListener listener) {
        mListener = listener;
        return this;
    }

    public ViewPropertyAnimator setUpdateListener(
            ValueAnimator.AnimatorUpdateListener listener) {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/view/ViewPropertyAnimator;->setUpdateListener("
                + "Landroid/animation/ValueAnimator$AnimatorUpdateListener;)"
                + "Landroid/view/ViewPropertyAnimator;");
    }

    public ViewPropertyAnimator withStartAction(Runnable runnable) {
        mPendingStartAction = runnable;
        return this;
    }

    public ViewPropertyAnimator withEndAction(Runnable runnable) {
        mPendingEndAction = runnable;
        return this;
    }

    public ViewPropertyAnimator withLayer() {
        throw new UnsupportedOperationException("Tartine: not implemented: "
                + "Landroid/view/ViewPropertyAnimator;->withLayer()"
                + "Landroid/view/ViewPropertyAnimator;");
    }

    /**
     * AOSP ViewPropertyAnimator.start: launch the pending batch. A batch that
     * is still running on this animator is ended first (the device reuses its
     * temp ValueAnimator); the pending values survive because they describe
     * the batch being started now.
     */
    public void start() {
        // A superseded batch ends the way ValueAnimator.cancel ends it, which
        // also keeps the transient-state count balanced. Pending values are
        // left alone: they belong to the batch being started now.
        endRunningAnimation();
        RunningAnimation animation = new RunningAnimation();
        mRunning = animation;
        mView.setHasTransientState(true);
        Animator.AnimatorListener listener = mListener;
        if (listener != null) {
            listener.onAnimationStart(animation.token);
        }
        if (mPendingStartAction != null) {
            Runnable action = mPendingStartAction;
            mPendingStartAction = null;
            action.run();
        }
        animation.choreographer.postFrameCallback(animation);
    }

    /**
     * AOSP ViewPropertyAnimator.cancel + ValueAnimator.cancel: cancel callbacks
     * then end callbacks; the end action is discarded, not run.
     */
    public void cancel() {
        endRunningAnimation();
        clearPending();
        mPendingEndAction = null;
    }

    /**
     * Ends the running batch the way {@code ValueAnimator.cancel()} does:
     * cancel then end callbacks, transient state released, end action dropped
     * by the caller. No-op when nothing is running.
     */
    private void endRunningAnimation() {
        RunningAnimation animation = mRunning;
        if (animation == null) {
            return;
        }
        mRunning = null;
        animation.detach();
        mView.setHasTransientState(false);
        Animator.AnimatorListener listener = mListener;
        if (listener != null) {
            listener.onAnimationCancel(animation.token);
            listener.onAnimationEnd(animation.token);
        }
    }

    /**
     * AOSP animateProperty: snapshot the from value now, and cancel only a
     * running batch that already animates this property. Cancelling that
     * underlying animator must not drop the other pending properties, so this
     * goes through {@link #endRunningAnimation()} rather than {@link #cancel()}.
     */
    private ViewPropertyAnimator animateProperty(int property, float value) {
        if (mRunning != null && mRunning.includes(property)) {
            endRunningAnimation();
        }
        mPendingFrom[property] = getValue(property);
        mPendingTo[property] = value;
        mPendingSet[property] = true;
        return this;
    }

    /** AOSP animatePropertyBy: the target is the current value plus the delta. */
    private ViewPropertyAnimator animatePropertyBy(int property, float byValue) {
        if (mRunning != null && mRunning.includes(property)) {
            endRunningAnimation();
        }
        float from = getValue(property);
        mPendingFrom[property] = from;
        mPendingTo[property] = from + byValue;
        mPendingSet[property] = true;
        return this;
    }

    private void clearPending() {
        for (int i = 0; i < PROPERTY_COUNT; i++) {
            mPendingSet[i] = false;
            mPendingFrom[i] = 0f;
            mPendingTo[i] = 0f;
        }
    }

    private float getValue(int property) {
        switch (property) {
            case ALPHA:
                return mView.getAlpha();
            case TRANSLATION_X:
                return mView.getTranslationX();
            case TRANSLATION_Y:
                return mView.getTranslationY();
            case TRANSLATION_Z:
                return mView.getTranslationZ();
            case SCALE_X:
                return mView.getScaleX();
            case SCALE_Y:
                return mView.getScaleY();
            case ROTATION:
                return mView.getRotation();
            case ROTATION_X:
                return mView.getRotationX();
            case ROTATION_Y:
                return mView.getRotationY();
            case X:
                return mView.getX();
            case Y:
                return mView.getY();
            case Z:
                return mView.getZ();
            default:
                throw new IllegalArgumentException("unknown property: " + property);
        }
    }

    private void setValue(int property, float value) {
        switch (property) {
            case ALPHA:
                mView.setAlpha(value);
                break;
            case TRANSLATION_X:
                mView.setTranslationX(value);
                break;
            case TRANSLATION_Y:
                mView.setTranslationY(value);
                break;
            case TRANSLATION_Z:
                mView.setTranslationZ(value);
                break;
            case SCALE_X:
                mView.setScaleX(value);
                break;
            case SCALE_Y:
                mView.setScaleY(value);
                break;
            case ROTATION:
                mView.setRotation(value);
                break;
            case ROTATION_X:
                mView.setRotationX(value);
                break;
            case ROTATION_Y:
                mView.setRotationY(value);
                break;
            case X:
                mView.setX(value);
                break;
            case Y:
                mView.setY(value);
                break;
            case Z:
                mView.setZ(value);
                break;
            default:
                throw new IllegalArgumentException("unknown property: " + property);
        }
    }

    /**
     * One started batch: the pending from/to values plus its frame callback.
     * Construction consumes the pending set, so the next fluent chain on this
     * animator starts clean.
     */
    private final class RunningAnimation implements Choreographer.FrameCallback {

        private final int[] properties;
        private final float[] from;
        private final float[] to;
        private final Animator token = new ValueAnimator();
        private final Choreographer choreographer = Choreographer.getInstance();
        private long startTimeNanos = Long.MIN_VALUE;
        private boolean detached;

        RunningAnimation() {
            int count = 0;
            for (int property = 0; property < PROPERTY_COUNT; property++) {
                if (mPendingSet[property]) {
                    count++;
                }
            }
            properties = new int[count];
            from = new float[count];
            to = new float[count];
            int index = 0;
            for (int property = 0; property < PROPERTY_COUNT; property++) {
                if (!mPendingSet[property]) {
                    continue;
                }
                properties[index] = property;
                from[index] = mPendingFrom[property];
                to[index] = mPendingTo[property];
                index++;
            }
            clearPending();
        }

        boolean includes(int property) {
            for (int candidate : properties) {
                if (candidate == property) {
                    return true;
                }
            }
            return false;
        }

        /** Stops frame delivery without firing any listener callback. */
        void detach() {
            detached = true;
            choreographer.removeFrameCallback(this);
        }

        @Override
        public void doFrame(long frameTimeNanos) {
            if (detached) {
                return;
            }
            if (startTimeNanos == Long.MIN_VALUE) {
                startTimeNanos = frameTimeNanos;
            }
            long elapsedMillis = (frameTimeNanos - startTimeNanos) / NANOS_PER_MILLI;
            if (elapsedMillis < mStartDelay) {
                choreographer.postFrameCallback(this);
                return;
            }
            float fraction = mDuration <= 0 ? 1f
                    : (float) (elapsedMillis - mStartDelay) / (float) mDuration;
            if (fraction < 0f) {
                fraction = 0f;
            }
            boolean ended = fraction >= 1f;
            if (ended) {
                fraction = 1f;
            }
            float interpolated = mInterpolator == null
                    ? fraction : mInterpolator.getInterpolation(fraction);
            for (int i = 0; i < properties.length; i++) {
                setValue(properties[i],
                        from[i] + (to[i] - from[i]) * interpolated);
            }
            mView.invalidate();
            if (ended) {
                finish();
            } else {
                choreographer.postFrameCallback(this);
            }
        }

        private void finish() {
            detach();
            mRunning = null;
            mView.setHasTransientState(false);
            Animator.AnimatorListener listener = mListener;
            if (listener != null) {
                listener.onAnimationEnd(token);
            }
            if (mPendingEndAction != null) {
                Runnable action = mPendingEndAction;
                mPendingEndAction = null;
                action.run();
            }
        }
    }
}
