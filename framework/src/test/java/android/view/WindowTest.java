package android.view;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import org.junit.jupiter.api.Test;

/** Window chrome state that is visible through its decor. */
class WindowTest {

    @Test
    void backgroundDrawableReplacesTheDecorBackground() {
        Window window = new Window(new Context());
        ColorDrawable transparent = new ColorDrawable(0);

        window.setBackgroundDrawable(transparent);

        assertSame(transparent, window.getBackgroundDrawable());
        assertSame(transparent, window.getDecorView().getBackground());

        window.setBackgroundDrawable(null);
        assertNull(window.getDecorView().getBackground());
    }
}
