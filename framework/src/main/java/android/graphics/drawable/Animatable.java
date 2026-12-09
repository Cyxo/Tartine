package android.graphics.drawable;

/**
 * AOSP {@code Animatable}: the common contract for drawables that can start
 * and stop an animation. Implementations own their animation clock; this
 * interface deliberately contains no desktop-specific behavior.
 */
public interface Animatable {

    void start();

    void stop();

    boolean isRunning();
}
