package android.graphics.drawable;

/**
 * AOSP {@code AnimatedStateListDrawable}: a {@link StateListDrawable} whose
 * state changes may animate between their drawables. Static state selection
 * is the selector behavior; the optional {@code <transition>} records are
 * accepted and applied instantly (no animator engine yet).
 */
public class AnimatedStateListDrawable extends StateListDrawable {

    public AnimatedStateListDrawable() {
    }

    /**
     * AOSP {@code addTransition}: the {@code <animated-selector>} children
     * carry transition records keyed by item ids. Without an animator engine
     * the target state's drawable still shows, so the record is accepted as a
     * no-op instead of failing inflation.
     */
    public void addTransition(int fromId, int toId, Drawable transition,
            boolean reversible) {
    }

    public boolean isStateful() {
        return true;
    }
}