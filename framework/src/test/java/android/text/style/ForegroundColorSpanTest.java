package android.text.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.text.TextPaint;
import org.junit.jupiter.api.Test;

/** AOSP parity for the span Compose attaches to styled text runs. */
class ForegroundColorSpanTest {

    @Test
    void updateDrawStateAppliesTheForegroundColor() {
        ForegroundColorSpan span = new ForegroundColorSpan(0xFF123456);
        TextPaint paint = new TextPaint();
        paint.setColor(0xFF000000);

        span.updateDrawState(paint);

        assertEquals(0xFF123456, paint.getColor());
        assertEquals(0xFF123456, span.getForegroundColor());
        assertEquals(0, span.describeContents());
        assertEquals(2, span.getSpanTypeId(),
                "AOSP TextUtils.FOREGROUND_COLOR_SPAN parcel id");
        assertSame(span, span.getUnderlying());
    }

    @Test
    void updateDrawStateReplacesRatherThanBlends() {
        TextPaint paint = new TextPaint();
        new ForegroundColorSpan(0xFF00FF00).updateDrawState(paint);
        new ForegroundColorSpan(0xFF0000FF).updateDrawState(paint);

        assertEquals(0xFF0000FF, paint.getColor());
    }
}
