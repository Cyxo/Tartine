package android.animation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * AOSP {@code android.animation.AnimatorSet} reduced to its two composition
 * rules: animators grouped with {@link Builder#with} run together, and groups
 * play one after another ({@link #playSequentially}, {@link Builder#before} and
 * {@link Builder#after}). Children keep their own timing; the set advances when
 * every child of the current group has ended.
 */
public class AnimatorSet extends Animator {

    private ArrayList<Stage> mStages = new ArrayList<>();
    private ArrayList<ChildListener> mActiveListeners = new ArrayList<>();
    private TimeInterpolator mInterpolator;
    private long mStartDelay;
    private boolean mStarted;
    private boolean mRunning;
    private boolean mTerminating;
    private int mCurrentStage;
    private int mRunningChildren;

    public AnimatorSet() {
    }

    /** One group of animators that start and run together. */
    private static final class Stage {
        private final ArrayList<Animator> animators = new ArrayList<>();
    }

    /** Advances the set once per child end; detaches itself when fired. */
    private final class ChildListener extends AnimatorListenerAdapter {
        private final Animator mAnimator;
        private boolean mDone;

        ChildListener(Animator animator) {
            mAnimator = animator;
        }

        void detach() {
            mAnimator.removeListener(this);
            mActiveListeners.remove(this);
        }

        @Override
        public void onAnimationEnd(Animator animation) {
            if (mDone) {
                return;
            }
            mDone = true;
            detach();
            onChildEnded();
        }
    }

    /** AOSP AnimatorSet.play: reuse the one graph node for this identity. */
    public Builder play(Animator anim) {
        if (anim == null) {
            return null;
        }
        for (int i = 0; i < mStages.size(); i++) {
            if (mStages.get(i).animators.contains(anim)) {
                return new Builder(i);
            }
        }
        Stage stage = new Stage();
        stage.animators.add(anim);
        mStages.add(stage);
        return new Builder(mStages.size() - 1);
    }

    /** AOSP AnimatorSet.playTogether: one group, every child at once. */
    public void playTogether(Animator... items) {
        mStages.clear();
        if (items == null) {
            return;
        }
        Stage stage = new Stage();
        for (Animator item : items) {
            if (item != null) {
                stage.animators.add(item);
            }
        }
        mStages.add(stage);
    }

    public void playTogether(Collection<Animator> items) {
        mStages.clear();
        if (items == null) {
            return;
        }
        Stage stage = new Stage();
        for (Animator item : items) {
            if (item != null) {
                stage.animators.add(item);
            }
        }
        mStages.add(stage);
    }

    /** AOSP AnimatorSet.playSequentially: one group per child, in order. */
    public void playSequentially(Animator... items) {
        mStages.clear();
        if (items == null) {
            return;
        }
        for (Animator item : items) {
            if (item != null) {
                Stage stage = new Stage();
                stage.animators.add(item);
                mStages.add(stage);
            }
        }
    }

    public void playSequentially(List<Animator> items) {
        mStages.clear();
        if (items == null) {
            return;
        }
        for (Animator item : items) {
            if (item != null) {
                Stage stage = new Stage();
                stage.animators.add(item);
                mStages.add(stage);
            }
        }
    }

    /** AOSP AnimatorSet.getChildAnimations: the flattened child list. */
    public ArrayList<Animator> getChildAnimations() {
        ArrayList<Animator> children = new ArrayList<>();
        for (Stage stage : mStages) {
            children.addAll(stage.animators);
        }
        return children;
    }

    /** AOSP AnimatorSet.setTarget: forwarded to every child. */
    @Override
    public void setTarget(Object target) {
        for (Stage stage : mStages) {
            for (Animator child : stage.animators) {
                child.setTarget(target);
            }
        }
    }

    @Override
    public void setupStartValues() {
        for (Stage stage : mStages) {
            for (Animator child : stage.animators) {
                child.setupStartValues();
            }
        }
    }

    @Override
    public void setupEndValues() {
        for (Stage stage : mStages) {
            for (Animator child : stage.animators) {
                child.setupEndValues();
            }
        }
    }

    /** AOSP AnimatorSet.setInterpolator: applied to the children it drives. */
    @Override
    public void setInterpolator(TimeInterpolator interpolator) {
        mInterpolator = interpolator;
        for (Stage stage : mStages) {
            for (Animator child : stage.animators) {
                child.setInterpolator(interpolator);
            }
        }
    }

    @Override
    public TimeInterpolator getInterpolator() {
        return mInterpolator;
    }

    /** AOSP AnimatorSet.setDuration: forwarded to every child. */
    @Override
    public AnimatorSet setDuration(long duration) {
        for (Stage stage : mStages) {
            for (Animator child : stage.animators) {
                child.setDuration(duration);
            }
        }
        return this;
    }

    /** Total duration: the sum of each group's longest child. */
    @Override
    public long getDuration() {
        long total = 0;
        for (Stage stage : mStages) {
            long stageDuration = 0;
            for (Animator child : stage.animators) {
                long duration = child.getTotalDuration();
                if (duration == DURATION_INFINITE) {
                    return DURATION_INFINITE;
                }
                stageDuration = Math.max(stageDuration, duration);
            }
            total += stageDuration;
        }
        return total;
    }

    /**
     * Recorded like AOSP, but not scheduled: the shell Choreographer does not
     * yet honor frame-callback delays, so a start delay cannot be timed.
     */
    @Override
    public void setStartDelay(long startDelay) {
        mStartDelay = startDelay;
    }

    @Override
    public long getStartDelay() {
        return mStartDelay;
    }

    @Override
    public boolean isRunning() {
        return mRunning;
    }

    @Override
    public boolean isStarted() {
        return mStarted;
    }

    @Override
    public void start() {
        if (mStarted) {
            cancel();
        }
        mStarted = true;
        mRunning = true;
        mTerminating = false;
        dispatchStartListeners();
        mCurrentStage = -1;
        startNextStage();
    }

    @Override
    public void cancel() {
        if (!mStarted) {
            return;
        }
        mTerminating = true;
        detachAll();
        for (Stage stage : mStages) {
            for (Animator child : stage.animators) {
                if (child.isStarted()) {
                    child.cancel();
                }
            }
        }
        mTerminating = false;
        mRunning = false;
        mStarted = false;
        dispatchCancelListeners();
        dispatchEndListeners();
    }

    /** AOSP AnimatorSet.end: end every started child, then the set itself. */
    @Override
    public void end() {
        boolean notify = mStarted;
        mTerminating = true;
        detachAll();
        for (Stage stage : mStages) {
            for (Animator child : stage.animators) {
                if (child.isStarted()) {
                    child.end();
                }
            }
        }
        mTerminating = false;
        mRunning = false;
        mStarted = false;
        if (notify) {
            dispatchEndListeners();
        }
    }

    @Override
    public AnimatorSet clone() {
        AnimatorSet clone = (AnimatorSet) super.clone();
        clone.mStages = new ArrayList<>();
        for (Stage stage : mStages) {
            Stage copy = new Stage();
            for (Animator child : stage.animators) {
                copy.animators.add(child.clone());
            }
            clone.mStages.add(copy);
        }
        clone.mActiveListeners = new ArrayList<>();
        clone.mStarted = false;
        clone.mRunning = false;
        clone.mTerminating = false;
        return clone;
    }

    private void startNextStage() {
        mCurrentStage++;
        if (mCurrentStage >= mStages.size()) {
            finish();
            return;
        }
        Stage stage = mStages.get(mCurrentStage);
        int stageIndex = mCurrentStage;
        mRunningChildren = stage.animators.size();
        if (mRunningChildren == 0) {
            startNextStage();
            return;
        }
        for (Animator child : stage.animators) {
            // A zero-duration child can end synchronously and advance the
            // set re-entrantly; stop iterating the stale group then.
            if (!mRunning || mCurrentStage != stageIndex) {
                return;
            }
            if (mInterpolator != null) {
                child.setInterpolator(mInterpolator);
            }
            ChildListener listener = new ChildListener(child);
            mActiveListeners.add(listener);
            child.addListener(listener);
            child.start();
        }
    }

    private void onChildEnded() {
        if (!mRunning || mTerminating) {
            return;
        }
        mRunningChildren--;
        if (mRunningChildren == 0) {
            startNextStage();
        }
    }

    private void finish() {
        mRunning = false;
        mStarted = false;
        dispatchEndListeners();
    }

    private void detachAll() {
        for (ChildListener listener : new ArrayList<>(mActiveListeners)) {
            listener.detach();
        }
        mActiveListeners.clear();
    }

    /**
     * AOSP AnimatorSet.Builder: {@code with} joins the current group,
     * {@code before}/{@code after} place another animator in a neighboring
     * group relative to the one {@link #play} opened.
     */
    public class Builder {
        private int mStageIndex;

        Builder(int stageIndex) {
            mStageIndex = stageIndex;
        }

        public Builder with(Animator anim) {
            mStages.get(mStageIndex).animators.add(anim);
            return this;
        }

        /** This builder's animator plays before {@code anim}. */
        public Builder before(Animator anim) {
            Stage stage = new Stage();
            stage.animators.add(anim);
            mStages.add(mStageIndex + 1, stage);
            return this;
        }

        /** This builder's animator plays after {@code anim}. */
        public Builder after(Animator anim) {
            Stage stage = new Stage();
            stage.animators.add(anim);
            mStages.add(mStageIndex, stage);
            mStageIndex++;
            return this;
        }
    }
}
