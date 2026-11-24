package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.view.View;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** AOSP {@code TextView} desired-width limits and exact parent specs. */
class TextViewMeasurementTest {

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        GfxBackend.install(new RecordingBackend());
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    @Test
    void maxWidthClampsDesiredWidthButNotAnExactParentSpec() {
        TextView view = new TextView(new Context());
        view.setText("A long line that needs more than forty pixels");

        assertEquals(Integer.MAX_VALUE, view.getMaxWidth());
        view.setMaxWidth(40);
        assertEquals(40, view.getMaxWidth());

        view.measure(spec(1000, View.MeasureSpec.MODE_AT_MOST),
                spec(0, View.MeasureSpec.MODE_UNSPECIFIED));
        assertTrue(view.getMeasuredWidth() <= 40,
                "desired width must respect the pixel maximum");

        view.measure(spec(200, View.MeasureSpec.MODE_EXACTLY),
                spec(0, View.MeasureSpec.MODE_UNSPECIFIED));
        assertEquals(200, view.getMeasuredWidth());
    }

    private static int spec(int size, int mode) {
        return View.MeasureSpec.makeMeasureSpec(size, mode);
    }
}
