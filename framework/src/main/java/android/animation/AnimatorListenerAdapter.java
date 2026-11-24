package android.animation;

/**
 * AOSP {@code android.animation.AnimatorListenerAdapter}: empty implementations
 * of every {@link Animator.AnimatorListener} and
 * {@link Animator.AnimatorPauseListener} method, so a subclass overrides only
 * the callbacks it cares about. androidx.recyclerview's DefaultItemAnimator
 * listener extends this class, so it must exist for the guest DEX to link.
 *
 * <p>The one non-empty body is AOSP's {@code onAnimationEnd(Animator)}, which
 * forwards to the reverse-aware overload exactly as on the device.
 */
public abstract class AnimatorListenerAdapter
        implements Animator.AnimatorListener, Animator.AnimatorPauseListener {

    @Override
    public void onAnimationCancel(Animator animation) {
    }

    @Override
    public void onAnimationEnd(Animator animation) {
        onAnimationEnd(animation, false);
    }

    @Override
    public void onAnimationEnd(Animator animation, boolean isReverse) {
    }

    @Override
    public void onAnimationStart(Animator animation) {
    }

    @Override
    public void onAnimationStart(Animator animation, boolean isReverse) {
    }

    @Override
    public void onAnimationRepeat(Animator animation) {
    }

    @Override
    public void onAnimationPause(Animator animation) {
    }

    @Override
    public void onAnimationResume(Animator animation) {
    }
}
