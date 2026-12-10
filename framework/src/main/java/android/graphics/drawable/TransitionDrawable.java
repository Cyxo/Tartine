package android.graphics.drawable;

import android.graphics.Canvas;

/**
 * AOSP {@code TransitionDrawable}: a {@link LayerDrawable} that shows one
 * layer at a time and cross-fades on {@code startTransition}. The cross-fade
 * itself needs the animator engine; here the transition applies its endpoint
 * immediately so a static render shows the reached layer instead of stacking
 * both.
 */
public class TransitionDrawable extends LayerDrawable {

    private int mActiveIndex;
    private boolean mCrossFade;

    public TransitionDrawable() {
    }

    public TransitionDrawable(Drawable[] layers) {
        super(layers);
    }

    public void startTransition(int durationMillis) {
        mActiveIndex = getNumberOfLayers() > 1 ? 1 : 0;
        invalidateSelf();
    }

    public void resetTransition() {
        mActiveIndex = 0;
        invalidateSelf();
    }

    public void reverseTransition(int durationMillis) {
        if (getNumberOfLayers() > 1) {
            mActiveIndex = mActiveIndex == 0 ? 1 : 0;
        }
        invalidateSelf();
    }

    public boolean isCrossFadeEnabled() {
        return mCrossFade;
    }

    public void setCrossFadeEnabled(boolean enabled) {
        mCrossFade = enabled;
    }

    @Override
    public void draw(Canvas canvas) {
        int count = getNumberOfLayers();
        if (count == 0) {
            return;
        }
        Drawable layer = getDrawable(Math.min(mActiveIndex, count - 1));
        if (layer != null) {
            layer.setBounds(getBounds());
            layer.draw(canvas);
        }
    }
}