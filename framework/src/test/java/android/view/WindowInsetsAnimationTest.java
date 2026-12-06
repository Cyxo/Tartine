package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.graphics.Insets;
import android.view.animation.Interpolator;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** WindowInsetsAnimation values, bounds and the View dispatch surface. */
class WindowInsetsAnimationTest {

    @Test
    void animationValuesFollowAosp() {
        Interpolator doubler = input -> input * 2f;
        WindowInsetsAnimation animation = new WindowInsetsAnimation(
                WindowInsets.Type.ime(), doubler, 250L);

        assertEquals(WindowInsets.Type.ime(), animation.getTypeMask());
        assertSame(doubler, animation.getInterpolator());
        assertEquals(250L, animation.getDurationMillis());
        assertEquals(1f, animation.getAlpha());
        assertEquals(0f, animation.getFraction());

        animation.setFraction(0.25f);
        animation.setAlpha(0.5f);
        assertEquals(0.25f, animation.getFraction());
        assertEquals(0.5f, animation.getInterpolatedFraction(),
                "the interpolator maps the raw fraction");
        assertEquals(0.5f, animation.getAlpha());

        WindowInsetsAnimation plain = new WindowInsetsAnimation(
                WindowInsets.Type.statusBars(), null, 0L);
        plain.setFraction(0.75f);
        assertEquals(0.75f, plain.getInterpolatedFraction(),
                "no interpolator means the raw fraction");
    }

    @Test
    void boundsArithmeticAndInset() {
        WindowInsetsAnimation.Bounds bounds = new WindowInsetsAnimation.Bounds(
                Insets.of(0, 10, 0, 0), Insets.of(0, 100, 0, 20));

        assertEquals(Insets.of(0, 10, 0, 0), bounds.getLowerBound());
        assertEquals(Insets.of(0, 100, 0, 20), bounds.getUpperBound());
        WindowInsetsAnimation.Bounds reduced = bounds.inset(Insets.of(0, 5, 0, 0));
        assertEquals(Insets.of(0, 5, 0, 0), reduced.getLowerBound());
        assertEquals(Insets.of(0, 95, 0, 20), reduced.getUpperBound());
        assertNotNull(bounds.toString());
    }

    @Test
    void callbackDefaultsKeepThePlatformContract() {
        List<WindowInsetsAnimation> progress = new ArrayList<>();
        WindowInsetsAnimation.Callback callback =
                new WindowInsetsAnimation.Callback(
                        WindowInsetsAnimation.Callback.DISPATCH_MODE_STOP) {
                    @Override
                    public WindowInsets onProgress(WindowInsets insets,
                            List<WindowInsetsAnimation> animations) {
                        progress.addAll(animations);
                        return insets;
                    }
                };
        WindowInsetsAnimation animation = new WindowInsetsAnimation(
                WindowInsets.Type.navigationBars(), null, 10L);
        WindowInsetsAnimation.Bounds bounds =
                new WindowInsetsAnimation.Bounds(Insets.NONE, Insets.NONE);
        WindowInsets insets = WindowInsets.desktop(10, 10);

        assertEquals(WindowInsetsAnimation.Callback.DISPATCH_MODE_STOP,
                callback.getDispatchMode());
        assertSame(bounds, callback.onStart(animation, bounds));
        assertSame(insets, callback.onProgress(insets,
                List.of(animation)));
        assertEquals(List.of(animation), progress);
        callback.onPrepare(animation);
        callback.onEnd(animation);
    }

    @Test
    void viewStoresTheCallbackAndDispatchesEveryHook() {
        View view = new View(new Context());
        List<String> events = new ArrayList<>();
        WindowInsetsAnimation animation = new WindowInsetsAnimation(
                WindowInsets.Type.statusBars(), null, 10L);
        WindowInsetsAnimation.Bounds bounds =
                new WindowInsetsAnimation.Bounds(Insets.NONE, Insets.NONE);
        final WindowInsets insets = WindowInsets.desktop(10, 10);
        WindowInsetsAnimation.Callback callback =
                new WindowInsetsAnimation.Callback(
                        WindowInsetsAnimation.Callback
                                .DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                    @Override
                    public void onPrepare(WindowInsetsAnimation event) {
                        events.add("prepare");
                    }

                    @Override
                    public WindowInsets onProgress(WindowInsets current,
                            List<WindowInsetsAnimation> animations) {
                        events.add("progress");
                        return current;
                    }

                    @Override
                    public WindowInsetsAnimation.Bounds onStart(
                            WindowInsetsAnimation event,
                            WindowInsetsAnimation.Bounds current) {
                        events.add("start");
                        return current;
                    }

                    @Override
                    public void onEnd(WindowInsetsAnimation event) {
                        events.add("end");
                    }
                };

        view.setWindowInsetsAnimationCallback(callback);
        view.dispatchWindowInsetsAnimationPrepare(animation);
        assertSame(bounds, view.dispatchWindowInsetsAnimationStart(
                animation, bounds));
        assertSame(insets, view.dispatchWindowInsetsAnimationProgress(
                insets, List.of(animation)));
        view.dispatchWindowInsetsAnimationEnd(animation);

        assertEquals(List.of("prepare", "start", "progress", "end"),
                events);
        assertTrue(callback.getDispatchMode()
                == WindowInsetsAnimation.Callback
                        .DISPATCH_MODE_CONTINUE_ON_SUBTREE);
        assertFalse(events.isEmpty());
    }
}
