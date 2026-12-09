package android.graphics.drawable;

import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Canvas;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxSurface;
import tartine.gfx.testing.RecordingBackend;

/** GradientDrawable geometry that differs between corners. */
class GradientDrawableTest {

    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    @Test
    void individualCornerRadiiArePreservedInPath() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(0xFF202020);
        drawable.setCornerRadii(new float[] {
                32, 32, 32, 32, 0, 0, 0, 0
        });
        drawable.setBounds(0, 0, 480, 180);

        try (GfxSurface surface = backend.createSurface(480, 180)) {
            drawable.draw(Canvas.tartineCreate(surface.getCanvas()));
        }

        assertTrue(backend.calls.stream().anyMatch(call -> call.startsWith("drawPath(")),
                () -> "expected per-corner path, got " + backend.calls);
    }
}
