package android.animation;

import java.util.ArrayList;

/**
 * AOSP {@code android.animation.Animator} base: listener bookkeeping, pause
 * state and the no-op hooks every subclass shares. The device class is
 * abstract; the skeleton surface is concrete, so timing methods default to
 * "no animation" (duration 0, not running) instead of throwing.
 */
public class Animator implements Cloneable {

    public static final long DURATION_INFINITE = -1L;

    private ArrayList<Animator.AnimatorListener> mListeners;
    private ArrayList<Animator.AnimatorPauseListener> mPauseListeners;
    private boolean mPaused;

    /** AOSP Animator(): an empty base constructor. */
    public Animator() {
    }

    /** AOSP Animator.addListener: null is ignored, listeners persist. */
    public void addListener(Animator.AnimatorListener listener) {
        if (listener == null) {
            return;
        }
        if (mListeners == null) {
            mListeners = new ArrayList<>();
        }
        mListeners.add(listener);
    }

    public void addPauseListener(Animator.AnimatorPauseListener listener) {
        if (listener == null) {
            return;
        }
        if (mPauseListeners == null) {
            mPauseListeners = new ArrayList<>();
        }
        mPauseListeners.add(listener);
    }

    /** AOSP Animator.cancel: no-op for a base animator. */
    public void cancel() {
    }

    /** AOSP Animator.clone: shallow copy with independent listener lists. */
    @Override
    public Animator clone() {
        try {
            Animator clone = (Animator) super.clone();
            if (mListeners != null) {
                clone.mListeners = new ArrayList<>(mListeners);
            }
            if (mPauseListeners != null) {
                clone.mPauseListeners = new ArrayList<>(mPauseListeners);
            }
            clone.mPaused = false;
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    /** AOSP Animator.end: no-op for a base animator. */
    public void end() {
    }

    /** AOSP Animator.getDuration: a base animator has no duration. */
    public long getDuration() {
        return 0;
    }

    public TimeInterpolator getInterpolator() {
        return null;
    }

    /** AOSP Animator.getListeners: a defensive copy, or null when empty. */
    public ArrayList<Animator.AnimatorListener> getListeners() {
        return mListeners == null ? null : new ArrayList<>(mListeners);
    }

    public long getStartDelay() {
        return 0;
    }

    /** AOSP Animator.getTotalDuration: delay plus duration. */
    public long getTotalDuration() {
        long duration = getDuration();
        if (duration == DURATION_INFINITE) {
            return DURATION_INFINITE;
        }
        return getStartDelay() + duration;
    }

    public boolean isPaused() {
        return mPaused;
    }

    public boolean isRunning() {
        return false;
    }

    public boolean isStarted() {
        return false;
    }

    /** AOSP Animator.pause: record the state and pulse pause listeners. */
    public void pause() {
        mPaused = true;
        if (mPauseListeners != null) {
            for (Animator.AnimatorPauseListener listener
                    : new ArrayList<>(mPauseListeners)) {
                listener.onAnimationPause(this);
            }
        }
    }

    public void removeAllListeners() {
        mListeners = null;
    }

    public void removeListener(Animator.AnimatorListener listener) {
        if (mListeners != null) {
            mListeners.remove(listener);
        }
    }

    public void removePauseListener(Animator.AnimatorPauseListener listener) {
        if (mPauseListeners != null) {
            mPauseListeners.remove(listener);
        }
    }

    /** AOSP Animator.resume: clear the pause state and notify. */
    public void resume() {
        mPaused = false;
        if (mPauseListeners != null) {
            for (Animator.AnimatorPauseListener listener
                    : new ArrayList<>(mPauseListeners)) {
                listener.onAnimationResume(this);
            }
        }
    }

    public Animator setDuration(long duration) {
        return this;
    }

    public void setInterpolator(TimeInterpolator value) {
    }

    public void setStartDelay(long startDelay) {
    }

    /** AOSP Animator.setTarget: only ObjectAnimator/AnimatorSet bind targets. */
    public void setTarget(Object target) {
    }

    public void setupEndValues() {
    }

    public void setupStartValues() {
    }

    /** AOSP Animator.start: no-op for a base animator. */
    public void start() {
    }

    /** Subclass dispatch: start callbacks over a listener snapshot. */
    protected final void dispatchStartListeners() {
        if (mListeners != null) {
            for (Animator.AnimatorListener listener : new ArrayList<>(mListeners)) {
                listener.onAnimationStart(this);
            }
        }
    }

    /** Subclass dispatch: cancel callbacks over a listener snapshot. */
    protected final void dispatchCancelListeners() {
        if (mListeners != null) {
            for (Animator.AnimatorListener listener : new ArrayList<>(mListeners)) {
                listener.onAnimationCancel(this);
            }
        }
    }

    /** Subclass dispatch: end callbacks over a listener snapshot. */
    protected final void dispatchEndListeners() {
        if (mListeners != null) {
            for (Animator.AnimatorListener listener : new ArrayList<>(mListeners)) {
                listener.onAnimationEnd(this);
            }
        }
    }

    public static interface AnimatorListener {

        public abstract void onAnimationCancel(Animator arg0);

        public abstract void onAnimationEnd(Animator arg0);

        /** AOSP: the reverse-aware overload forwards to the classic one. */
        public default void onAnimationEnd(Animator arg0, boolean arg1) {
            onAnimationEnd(arg0);
        }

        public abstract void onAnimationRepeat(Animator arg0);

        public abstract void onAnimationStart(Animator arg0);

        /** AOSP: the reverse-aware overload forwards to the classic one. */
        public default void onAnimationStart(Animator arg0, boolean arg1) {
            onAnimationStart(arg0);
        }
    }

    public static interface AnimatorPauseListener {

        public abstract void onAnimationPause(Animator arg0);

        public abstract void onAnimationResume(Animator arg0);
    }
}
