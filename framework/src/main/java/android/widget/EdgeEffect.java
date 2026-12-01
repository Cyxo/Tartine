package android.widget;

import android.content.Context;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.util.AttributeSet;

/**
 * Tartine: minimal overscroll-glow state, ported per-method from
 * aosp-frameworks-base/core/java/android/widget/EdgeEffect.java.
 *
 * <p>RecyclerView and NestedScrollView create an EdgeEffect for every glow
 * edge and drive it from their fling/scroll paths, so the class must exist and
 * answer the state queries those widgets make. The shell keeps the pull
 * distance and the finished flag ({@code onPull}/{@code onPullDistance} open a
 * glow, {@code onRelease}/{@code finish} close it); the glow raster and its
 * animation timing are not modelled yet, so {@link #draw} renders nothing and
 * reports the effect finished rather than asking for perpetual repaints, and
 * {@link #onAbsorb} leaves the effect finished (no absorb animation to play).
 */
public class EdgeEffect {

    /** AOSP EdgeEffect.DEFAULT_BLEND_MODE: the glow blends SRC_IN. */
    public static final BlendMode DEFAULT_BLEND_MODE = BlendMode.SRC_IN;

    private static final int STATE_IDLE = 0;
    private static final int STATE_PULL = 1;

    private int mState = STATE_IDLE;
    private float mDistance;
    private int mHeight;
    private int mColor = 0xFFFFFFFF;
    private BlendMode mBlendMode = DEFAULT_BLEND_MODE;

    /** AOSP EdgeEffect(Context): the glow starts finished. */
    public EdgeEffect(Context context) {
    }

    /** AOSP EdgeEffect(Context, AttributeSet): same state, style ignored. */
    public EdgeEffect(Context context, AttributeSet attrs) {
        this(context);
    }

    /** AOSP EdgeEffect.setSize: the glow's bounds in pixels. */
    public void setSize(int width, int height) {
        mHeight = height;
    }

    /** AOSP EdgeEffect.isFinished: no glow is showing or animating. */
    public boolean isFinished() {
        return mState == STATE_IDLE;
    }

    /** AOSP EdgeEffect.finish: stop the effect immediately. */
    public void finish() {
        mState = STATE_IDLE;
        mDistance = 0f;
    }

    /** AOSP EdgeEffect.onPull(deltaDistance): pull at the centre. */
    public void onPull(float deltaDistance) {
        onPullDistance(deltaDistance, 0.5f);
    }

    /** AOSP EdgeEffect.onPull(deltaDistance, displacement). */
    public void onPull(float deltaDistance, float displacement) {
        onPullDistance(deltaDistance, displacement);
    }

    /**
     * AOSP EdgeEffect.onPullDistance: accumulate the pull and answer how much
     * of it was consumed. The shell clamps the distance to [0, 1] and reports
     * the change, which is what the scrolling widgets use for nested-overscroll
     * consumption.
     */
    public float onPullDistance(float deltaDistance, float displacement) {
        mState = STATE_PULL;
        float previous = mDistance;
        mDistance = Math.max(0f, Math.min(1f, mDistance + deltaDistance));
        return mDistance - previous;
    }

    /** AOSP EdgeEffect.getDistance: the current pull distance, 0 when idle. */
    public float getDistance() {
        return mDistance;
    }

    /** AOSP EdgeEffect.onRelease: the finger left, the glow goes away. */
    public void onRelease() {
        finish();
    }

    /**
     * AOSP EdgeEffect.onAbsorb: a fling hit the edge. There is no absorb
     * animation on the shell yet, so the effect simply stays finished instead
     * of claiming a glow that would never be drawn.
     */
    public void onAbsorb(int velocity) {
        finish();
    }

    /**
     * AOSP EdgeEffect.draw: renders the glow and answers whether the caller
     * must invalidate again. The shell has no glow raster, so nothing is drawn
     * and the effect is finished afterwards.
     */
    public boolean draw(Canvas canvas) {
        finish();
        return false;
    }

    /** AOSP EdgeEffect.getMaxHeight: the glow's own height, or its bounds. */
    public int getMaxHeight() {
        return mHeight;
    }

    /** AOSP EdgeEffect.setColor: tint for the (not yet drawn) glow. */
    public void setColor(int color) {
        mColor = color;
    }

    /** AOSP EdgeEffect.getColor. */
    public int getColor() {
        return mColor;
    }

    /** AOSP EdgeEffect.setBlendMode. */
    public void setBlendMode(BlendMode blendMode) {
        mBlendMode = blendMode;
    }

    /** AOSP EdgeEffect.getBlendMode. */
    public BlendMode getBlendMode() {
        return mBlendMode;
    }
}
