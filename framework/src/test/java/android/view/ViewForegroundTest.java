package android.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/**
 * The {@code View} foreground model: {@code setForeground}/{@code
 * getForeground} round-trip and {@code onDrawForeground} places the drawable
 * by gravity. Material's {@code MaterialCardViewHelper} installs a clickable
 * foreground this way, and the draw path runs {@code onDrawForeground} after
 * the children (AOSP step 6).
 */
class ViewForegroundTest {

    /** A drawable that reports an intrinsic size and records its drawn bounds. */
    private static final class BoundsProbe extends Drawable {
        private final int intrinsicWidth;
        private final int intrinsicHeight;
        private Rect drawnBounds;
        private int draws;

        BoundsProbe(int intrinsicWidth, int intrinsicHeight) {
            this.intrinsicWidth = intrinsicWidth;
            this.intrinsicHeight = intrinsicHeight;
        }

        @Override
        public int getIntrinsicWidth() {
            return intrinsicWidth;
        }

        @Override
        public int getIntrinsicHeight() {
            return intrinsicHeight;
        }

        @Override
        public void draw(Canvas canvas) {
            draws++;
            drawnBounds = new Rect(getBounds());
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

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

    private Canvas canvas() {
        backend.createSurface(200, 200);
        return Canvas.tartineCreate(backend.lastSurface.getCanvas());
    }

    @Test
    void foregroundRoundTrips() {
        View view = new View(null);
        Drawable foreground = new BoundsProbe(10, 10);

        view.setForeground(foreground);

        assertSame(foreground, view.getForeground());
    }

    @Test
    void nullForegroundClears() {
        View view = new View(null);
        view.setForeground(new BoundsProbe(10, 10));

        view.setForeground(null);

        assertNull(view.getForeground());
    }

    @Test
    void defaultGravityIsFillAndDrawsAcrossTheView() {
        View view = new View(null);
        BoundsProbe foreground = new BoundsProbe(-1, -1);
        view.setForeground(foreground);
        view.layout(0, 0, 200, 80);

        assertEquals(Gravity.FILL, view.getForegroundGravity());
        view.draw(canvas());

        assertEquals(1, foreground.draws, "the foreground is drawn on top");
        assertEquals(new Rect(0, 0, 200, 80), foreground.drawnBounds,
                "FILL stretches the foreground across the view");
    }

    @Test
    void foregroundGravityAddsTheMissingAxes() {
        View view = new View(null);
        view.setForegroundGravity(Gravity.CENTER);

        assertEquals(Gravity.CENTER, view.getForegroundGravity());

        view.setForegroundGravity(Gravity.CENTER_VERTICAL);

        assertEquals(Gravity.CENTER_VERTICAL | Gravity.START,
                view.getForegroundGravity());
    }

    @Test
    void gravityFillStretchesCenterCenters() {
        Rect container = new Rect(0, 0, 100, 40);
        Rect out = new Rect();

        Gravity.apply(Gravity.FILL, 10, 10, container, out,
                View.LAYOUT_DIRECTION_LTR);

        assertEquals(new Rect(0, 0, 100, 40), out);

        Gravity.apply(Gravity.CENTER, 10, 10, container, out,
                View.LAYOUT_DIRECTION_LTR);

        assertEquals(new Rect(45, 15, 55, 25), out);
    }
}
