package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Insets;
import android.util.Size;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The desktop zero-inset WindowInsets model and its Type tags. */
class WindowInsetsTest {

    @Test
    void desktopWindowHasNoSystemInsetsButKeepsItsFrame() {
        WindowInsets insets = WindowInsets.desktop(480, 960);

        assertEquals(Insets.NONE, insets.getInsets(WindowInsets.Type.systemBars()));
        assertEquals(Insets.NONE,
                insets.getInsets(WindowInsets.Type.ime()));
        assertEquals(new Size(480, 960), insets.getFrame());
        assertFalse(insets.hasInsets());
        assertFalse(insets.hasSystemWindowInsets());
        assertFalse(insets.hasStableInsets());
        assertTrue(insets.isVisible(WindowInsets.Type.statusBars()));
        assertFalse(insets.isVisible(WindowInsets.Type.ime()));
        assertNull(insets.getDisplayCutout());
        assertNull(insets.getRoundedCorner(0));
        List<android.graphics.Rect> rects =
                insets.getBoundingRects(WindowInsets.Type.systemBars());
        assertTrue(rects.isEmpty());
    }

    @Test
    void typeTagsMatchThePlatformBitValues() {
        assertEquals(1, WindowInsets.Type.statusBars());
        assertEquals(2, WindowInsets.Type.navigationBars());
        assertEquals(4, WindowInsets.Type.captionBar());
        assertEquals(8, WindowInsets.Type.ime());
        assertEquals(16, WindowInsets.Type.systemGestures());
        assertEquals(32, WindowInsets.Type.mandatorySystemGestures());
        assertEquals(64, WindowInsets.Type.tappableElement());
        assertEquals(128, WindowInsets.Type.displayCutout());
        assertEquals(512, WindowInsets.Type.systemOverlays());
        assertEquals(7, WindowInsets.Type.systemBars());
    }

    @Test
    void replaceAndInsetFollowTheAospArithmetic() {
        WindowInsets replaced = WindowInsets.desktop(100, 100)
                .replaceSystemWindowInsets(10, 20, 30, 40);

        assertEquals(Insets.of(10, 20, 30, 40),
                replaced.getSystemWindowInsets());
        assertEquals(Insets.of(10, 20, 30, 40),
                replaced.getInsets(WindowInsets.Type.systemBars()));
        assertTrue(replaced.hasSystemWindowInsets());

        WindowInsets reduced = replaced.inset(10, 10, 10, 10);
        assertEquals(Insets.of(0, 10, 20, 30),
                reduced.getSystemWindowInsets());

        WindowInsets consumed = replaced.consumeSystemWindowInsets();
        assertTrue(consumed.isConsumed());
        assertEquals(Insets.NONE, consumed.getSystemWindowInsets());
        assertEquals(Insets.of(10, 20, 30, 40),
                replaced.getSystemWindowInsets(), "the source is unchanged");
    }

    @Test
    void equalityAndConsumedConstant() {
        assertNotNull(WindowInsets.CONSUMED);
        assertTrue(WindowInsets.CONSUMED.isConsumed());
        assertEquals(WindowInsets.desktop(10, 20), WindowInsets.desktop(10, 20));
        assertFalse(WindowInsets.desktop(10, 20)
                .equals(WindowInsets.desktop(10, 20)
                        .replaceSystemWindowInsets(1, 0, 0, 0)));
    }

    @Test
    void builderKeepsPerTypeInsetsAndVisibility() {
        WindowInsets built = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.statusBars(),
                        Insets.of(0, 24, 0, 0))
                .setInsets(WindowInsets.Type.navigationBars(),
                        Insets.of(0, 0, 0, 48))
                .setInsetsIgnoringVisibility(WindowInsets.Type.statusBars(),
                        Insets.of(0, 30, 0, 0))
                .setVisible(WindowInsets.Type.statusBars(), false)
                .setVisible(WindowInsets.Type.navigationBars(), true)
                .setFrame(480, 960)
                .build();

        assertEquals(Insets.of(0, 24, 0, 48),
                built.getInsets(WindowInsets.Type.systemBars()),
                "getInsets returns the live per-type values");
        assertEquals(Insets.of(0, 30, 0, 0),
                built.getInsetsIgnoringVisibility(
                        WindowInsets.Type.systemBars()));
        assertFalse(built.isVisible(WindowInsets.Type.statusBars()));
        assertTrue(built.isVisible(WindowInsets.Type.navigationBars()));
        assertFalse(built.isVisible(WindowInsets.Type.ime()));
        assertEquals(new Size(480, 960), built.getFrame());
        assertEquals(Insets.of(0, 30, 0, 0),
                built.getInsetsIgnoringVisibility(
                        WindowInsets.Type.statusBars()),
                "live and max maps stay independent");
    }

    @Test
    void builderLegacySettersMapLikeAosp() {
        WindowInsets legacy = new WindowInsets.Builder()
                .setSystemWindowInsets(Insets.of(10, 20, 30, 40))
                .build();

        assertEquals(Insets.of(10, 20, 30, 40),
                legacy.getSystemWindowInsets());
        assertEquals(Insets.of(0, 20, 0, 0),
                legacy.getInsets(WindowInsets.Type.statusBars()));
        assertEquals(Insets.of(10, 0, 30, 40),
                legacy.getInsets(WindowInsets.Type.navigationBars()));
        assertEquals(Insets.NONE, legacy.getStableInsets(),
                "stable insets need their own setter");

        WindowInsets stable = new WindowInsets.Builder()
                .setStableInsets(Insets.of(1, 2, 3, 4))
                .build();
        assertEquals(Insets.of(1, 2, 3, 4), stable.getStableInsets());
        assertTrue(stable.hasStableInsets());
        assertEquals(Insets.NONE, stable.getSystemWindowInsets());
    }

    @Test
    void maxInsetsForTheImeAreRejected() {
        WindowInsets insets = WindowInsets.desktop(10, 10);
        assertThrows(IllegalArgumentException.class,
                () -> insets.getInsetsIgnoringVisibility(
                        WindowInsets.Type.ime()));
        assertThrows(IllegalArgumentException.class,
                () -> new WindowInsets.Builder()
                        .setInsetsIgnoringVisibility(WindowInsets.Type.ime(),
                                Insets.of(0, 0, 0, 10)));
    }

    @Test
    void builderDefaultsAreConsumed() {
        WindowInsets empty = new WindowInsets.Builder().build();
        assertTrue(empty.isConsumed());
        assertFalse(empty.hasInsets());
        assertEquals(Insets.NONE,
                empty.getInsets(WindowInsets.Type.systemBars()));
    }

    @Test
    void copyKeepsEveryField() {
        WindowInsets source = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.statusBars(),
                        Insets.of(0, 5, 0, 0))
                .setVisible(WindowInsets.Type.statusBars(), true)
                .setFrame(100, 200)
                .build();

        assertEquals(source, new WindowInsets(source));
        assertEquals(source.hashCode(), new WindowInsets(source).hashCode());
    }
}
