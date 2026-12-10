package android.text.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.text.TextPaint;
import android.view.View;
import org.junit.jupiter.api.Test;

/** AOSP parity for the base clickable text run. */
class ClickableSpanTest {

    @Test
    void drawStateUnderlinesAndUsesTheLinkColor() {
        TextPaint paint = new TextPaint();
        paint.linkColor = 0xFF123456;
        PlainSpan span = new PlainSpan();

        span.updateDrawState(paint);

        assertTrue(paint.isUnderlineText());
        assertEquals(0xFF123456, paint.getColor());
    }

    @Test
    void drawStateKeepsTheTextColorWhenNoLinkColorIsSet() {
        TextPaint paint = new TextPaint();
        paint.setColor(0xFFABCDEF);

        new PlainSpan().updateDrawState(paint);

        assertTrue(paint.isUnderlineText());
        assertEquals(0xFFABCDEF, paint.getColor());
        assertEquals("ClickableSpan", new PlainSpan().toString());
    }

    private static final class PlainSpan extends ClickableSpan {
        @Override
        public void onClick(View widget) {
        }
    }
}
