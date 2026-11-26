package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/** AOSP {@code TextView} desired-width limits and exact parent specs. */
class TextViewMeasurementTest {

    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        GfxBackend.install(new RecordingBackend());
        AppResources.install(host);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
        AppResources.install(null);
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

    /**
     * AOSP reads {@code android:maxWidth} into the same limit as
     * {@link TextView#setMaxWidth(int)}; the debug log row's location label
     * relies on it to leave the timestamp its weighted share of the line.
     */
    @Test
    void inflatedMaxWidthClampsDesiredWidth() {
        final int layoutId = 0x7F030000;
        final int maxWidthPx = 120;
        host.putDocument(layoutId, new XmlNode(null, "android.widget.TextView",
                List.of(new XmlNode.Attribute(
                        "http://schemas.android.com/apk/res/android", "maxWidth",
                        0x0101011F, TypedValue.TYPE_DIMENSION,
                        maxWidthPx << TypedValue.COMPLEX_MANTISSA_SHIFT, null)),
                List.of()));

        TextView view = (TextView) new LayoutInflater(new Context())
                .inflate(layoutId, null);

        assertEquals(maxWidthPx, view.getMaxWidth());
        view.setText("A long line that needs more than one hundred and twenty pixels");
        view.measure(spec(1000, View.MeasureSpec.MODE_AT_MOST),
                spec(0, View.MeasureSpec.MODE_UNSPECIFIED));
        assertTrue(view.getMeasuredWidth() <= maxWidthPx,
                "android:maxWidth must clamp the desired width");
    }

    @Test
    void emptyAndNonemptyTextHaveTheSameSingleLineGeometry() {
        TextView view = new TextView(new Context());
        int width = spec(240, View.MeasureSpec.MODE_EXACTLY);
        int height = spec(1000, View.MeasureSpec.MODE_AT_MOST);

        view.setText("");
        view.measure(width, height);
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        final int emptyHeight = view.getMeasuredHeight();
        final int emptyBaseline = view.getBaseline();

        view.setText("q");
        view.measure(width, height);
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        int textHeight = view.getMeasuredHeight();
        int textBaseline = view.getBaseline();

        assertEquals(textHeight, emptyHeight,
                "typing must not resize a one-line editor");
        assertTrue(emptyBaseline >= 0,
                "an empty text layout still has a first-line baseline");
        assertEquals(textBaseline, emptyBaseline,
                "typing must not move baseline-aligned siblings");

        view.setText("");
        view.measure(width, height);
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        assertEquals(textHeight, view.getMeasuredHeight());
        assertEquals(textBaseline, view.getBaseline());
    }

    private static int spec(int size, int mode) {
        return View.MeasureSpec.makeMeasureSpec(size, mode);
    }
}
