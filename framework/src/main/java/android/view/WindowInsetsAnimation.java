package android.view;

import android.graphics.Insets;
import android.view.animation.Interpolator;
import java.util.List;

/**
 * AOSP WindowInsetsAnimation: the animation state for one inset type set.
 * The desktop shell never runs inset animations, but the class is a real
 * value object so callbacks and Compose can construct, inspect and compare
 * animations exactly like the platform.
 */
    public class WindowInsetsAnimation {

    private final int typeMask;
    private final Interpolator interpolator;
    private final long durationMillis;
    private float fraction;
    private float alpha = 1f;

    public WindowInsetsAnimation(int arg0, Interpolator arg1, long arg2) {
        typeMask = arg0;
        interpolator = arg1;
        durationMillis = arg2;
    }

    public float getAlpha() {
        return alpha;
    }

    public long getDurationMillis() {
        return durationMillis;
    }

    public float getFraction() {
        return fraction;
    }

    public float getInterpolatedFraction() {
        return interpolator != null
                ? interpolator.getInterpolation(fraction) : fraction;
    }

    public Interpolator getInterpolator() {
        return interpolator;
    }

    public int getTypeMask() {
        return typeMask;
    }

    public void setAlpha(float arg0) {
        alpha = arg0;
    }

    public void setFraction(float arg0) {
        fraction = arg0;
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public WindowInsetsAnimation() {
            this(0, null, 0);
        }
        public static class Bounds {

        private final Insets lowerBound;
        private final Insets upperBound;

        public Bounds(Insets arg0, Insets arg1) {
            lowerBound = arg0;
            upperBound = arg1;
        }

        public Insets getLowerBound() {
            return lowerBound;
        }

        public Insets getUpperBound() {
            return upperBound;
        }

        public WindowInsetsAnimation.Bounds inset(Insets arg0) {
            return new Bounds(Insets.subtract(lowerBound, arg0),
                    Insets.subtract(upperBound, arg0));
        }

        public String toString() {
            return "Bounds{lower=" + lowerBound + " upper=" + upperBound + '}';
        }

            /** Scratch mirror constructor (SkeletonGen). */
            public Bounds() {
                this(Insets.NONE, Insets.NONE);
            }
        }

    /**
     * AOSP WindowInsetsAnimation.Callback: the dispatch mode plus the four
     * animation hooks. onProgress is the only abstract hook; the rest keep
     * the platform defaults (no-op prepare/end, unchanged bounds on start).
     */
        public abstract static class Callback {

        public static final int DISPATCH_MODE_CONTINUE_ON_SUBTREE = 1;
        public static final int DISPATCH_MODE_STOP = 0;

        private final int dispatchMode;

        public Callback(int arg0) {
            dispatchMode = arg0;
        }

        public final int getDispatchMode() {
            return dispatchMode;
        }

        public void onEnd(WindowInsetsAnimation arg0) {
        }

        public void onPrepare(WindowInsetsAnimation arg0) {
        }

        public abstract WindowInsets onProgress(WindowInsets arg0,
                List<WindowInsetsAnimation> arg1);

        public WindowInsetsAnimation.Bounds onStart(WindowInsetsAnimation arg0,
                WindowInsetsAnimation.Bounds arg1) {
            return arg1;
        }
        }
    }
