package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** Drawable bounds must follow the view through every size change. */
class ViewResizeTest {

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
    void backgroundBoundsFollowTheViewAcrossLayouts() {
        View view = new View(null);
        BoundsProbe background = new BoundsProbe();
        view.setBackgroundDrawable(background);
        view.layout(0, 0, 100, 50);
        view.draw(canvas());

        view.layout(0, 0, 200, 80);
        view.draw(canvas());

        assertEquals(new Rect(0, 0, 200, 80), background.drawnBounds);
    }

    @Test
    void foregroundBoundsFollowTheViewAcrossLayouts() {
        View view = new View(null);
        BoundsProbe foreground = new BoundsProbe();
        view.setForeground(foreground);
        view.layout(0, 0, 100, 50);
        view.draw(canvas());

        view.layout(0, 0, 200, 80);
        view.draw(canvas());

        assertEquals(new Rect(0, 0, 200, 80), foreground.drawnBounds);
    }

    private Canvas canvas() {
        backend.createSurface(200, 200);
        return Canvas.tartineCreate(backend.lastSurface.getCanvas());
    }

    private static final class BoundsProbe extends Drawable {
        private Rect drawnBounds;

        @Override
        public void draw(Canvas canvas) {
            drawnBounds = new Rect(getBounds());
        }
    }
}
