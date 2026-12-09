package android.text.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import android.text.TextPaint;
import org.junit.jupiter.api.Test;

/** AOSP parity for background-colored text runs. */
class BackgroundColorSpanTest {

    @Test
    void updateDrawStateAppliesTheBackgroundColor() {
        BackgroundColorSpan span = new BackgroundColorSpan(0xFF123456);
        TextPaint paint = new TextPaint();

        span.updateDrawState(paint);

        assertEquals(0xFF123456, paint.bgColor);
        assertEquals(0xFF123456, span.getBackgroundColor());
        assertEquals(0, span.describeContents());
        assertEquals(3, span.getSpanTypeId(),
                "AOSP TextUtils.BACKGROUND_COLOR_SPAN parcel id");
        assertSame(span, span.getUnderlying());
    }

    @Test
    void updateDrawStateReplacesRatherThanBlends() {
        TextPaint paint = new TextPaint();
        new BackgroundColorSpan(0xFF00FF00).updateDrawState(paint);
        new BackgroundColorSpan(0xFF0000FF).updateDrawState(paint);

        assertEquals(0xFF0000FF, paint.bgColor);
    }
}
