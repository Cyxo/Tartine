package android.text.style;

import static org.junit.jupiter.api.Assertions.assertEquals;

import android.text.TextPaint;
import org.junit.jupiter.api.Test;

/** Proportional text sizing for span-styled runs. */
class RelativeSizeSpanTest {

    @Test
    void bothUpdatePathsScaleTheTextSize() {
        RelativeSizeSpan span = new RelativeSizeSpan(1.5f);
        TextPaint paint = new TextPaint();
        paint.setTextSize(20f);

        span.updateDrawState(paint);
        assertEquals(30f, paint.getTextSize());
        span.updateMeasureState(paint);
        assertEquals(45f, paint.getTextSize());
        assertEquals(1.5f, span.getSizeChange());
        assertEquals(3, span.getSpanTypeId());
        assertEquals(0, span.describeContents());
    }
}
