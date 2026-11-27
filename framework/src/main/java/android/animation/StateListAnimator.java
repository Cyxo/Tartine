package android.animation;

import android.util.StateSet;
import android.view.View;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * AOSP {@code android.animation.StateListAnimator}: runs the animator whose
 * state spec first matches the attached {@link View}'s drawable state. The
 * view owns the target through a weak reference; switching state cancels the
 * previous animator before starting the newly matched one.
 */
public class StateListAnimator implements Cloneable {

    private ArrayList<Tuple> mTuples = new ArrayList<>();
    private Tuple mLastMatch;
    private Animator mRunningAnimator;
    private WeakReference<View> mViewRef;
    private AnimatorListenerAdapter mAnimatorListener;

    public StateListAnimator() {
        initAnimatorListener();
    }

    private void initAnimatorListener() {
        mAnimatorListener = new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                animation.setTarget(null);
                if (mRunningAnimator == animation) {
                    mRunningAnimator = null;
                }
            }
        };
    }

    /** AOSP StateListAnimator.addState: first matching spec wins. */
    public void addState(int[] specs, Animator animator) {
        Tuple tuple = new Tuple(specs, animator);
        tuple.mAnimator.addListener(mAnimatorListener);
        mTuples.add(tuple);
    }

    /** The animator started by the latest state change, or null. */
    public Animator getRunningAnimator() {
        return mRunningAnimator;
    }

    public View getTarget() {
        return mViewRef == null ? null : mViewRef.get();
    }

    /**
     * AOSP StateListAnimator.setTarget: rebinding clears the old target from
     * every registered animator so it cannot keep animating a detached view.
     */
    public void setTarget(View view) {
        View current = getTarget();
        if (current == view) {
            return;
        }
        if (current != null) {
            clearTarget();
        }
        if (view != null) {
            mViewRef = new WeakReference<>(view);
        }
    }

    private void clearTarget() {
        for (Tuple tuple : mTuples) {
            tuple.mAnimator.setTarget(null);
        }
        mViewRef = null;
        mLastMatch = null;
        mRunningAnimator = null;
    }

    /** AOSP StateListAnimator.setState: cancel the old match, start the new. */
    public void setState(int[] state) {
        Tuple match = null;
        for (Tuple tuple : mTuples) {
            if (StateSet.stateSetMatches(tuple.mSpecs, state)) {
                match = tuple;
                break;
            }
        }
        if (match == mLastMatch) {
            return;
        }
        if (mLastMatch != null) {
            cancel();
        }
        mLastMatch = match;
        if (match != null) {
            start(match);
        }
    }

    private void start(Tuple match) {
        match.mAnimator.setTarget(getTarget());
        mRunningAnimator = match.mAnimator;
        mRunningAnimator.start();
    }

    private void cancel() {
        if (mRunningAnimator != null) {
            mRunningAnimator.cancel();
            mRunningAnimator = null;
        }
    }

    /** AOSP StateListAnimator.jumpToCurrentState: end the running animator. */
    public void jumpToCurrentState() {
        if (mRunningAnimator != null) {
            mRunningAnimator.end();
        }
    }

    public ArrayList<Tuple> getTuples() {
        return mTuples;
    }

    /** AOSP StateListAnimator.clone: fresh tuples and cloned animators. */
    @Override
    public StateListAnimator clone() {
        try {
            StateListAnimator clone = (StateListAnimator) super.clone();
            clone.mTuples = new ArrayList<>(mTuples.size());
            clone.mLastMatch = null;
            clone.mRunningAnimator = null;
            clone.mViewRef = null;
            clone.mAnimatorListener = null;
            clone.initAnimatorListener();
            for (Tuple tuple : mTuples) {
                Animator animatorClone = tuple.mAnimator.clone();
                animatorClone.removeListener(mAnimatorListener);
                clone.addState(tuple.mSpecs, animatorClone);
            }
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("cannot clone state list animator", e);
        }
    }

    /** AOSP StateListAnimator.Tuple: one state spec and its animator. */
    public static class Tuple {

        final int[] mSpecs;
        final Animator mAnimator;

        private Tuple(int[] specs, Animator animator) {
            mSpecs = specs;
            mAnimator = animator;
        }

        public int[] getSpecs() {
            return mSpecs;
        }

        public Animator getAnimator() {
            return mAnimator;
        }
    }
}
