package android.text.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.text.TextPaint;
import android.view.View;
import org.junit.jupiter.api.Test;

/** AOSP parity for URL runs used by confirmation bottom sheets. */
class UrlSpanTest {

    @Test
    void exposesTheUrlAndLinkAppearance() {
        URLSpan span = new URLSpan("https://example.com/help");
        TextPaint paint = new TextPaint();
        paint.linkColor = 0xFF102030;

        span.updateDrawState(paint);

        assertEquals("https://example.com/help", span.getURL());
        assertEquals("URLSpan{https://example.com/help}", span.toString());
        assertEquals(11, span.getSpanTypeId());
        assertEquals(0, span.describeContents());
        assertTrue(paint.isUnderlineText());
        assertEquals(0xFF102030, paint.getColor());
        assertSame(span, span.getUnderlying());
    }

    @Test
    void clickDispatchesViewIntentForUrl() {
        RecordingContext context = new RecordingContext();
        View view = new View(context);

        new URLSpan("https://example.com/help").onClick(view);

        assertEquals(Intent.ACTION_VIEW, context.action);
        assertEquals("https://example.com/help", context.data);
        assertEquals(context.getPackageName(), context.applicationId);
    }

    /** Records only the intent fields under assertion, not the intent itself. */
    private static final class RecordingContext extends Context {
        private String action;
        private String data;
        private String applicationId;

        @Override
        public void startActivity(Intent intent) {
            action = intent.getAction();
            data = intent.getData().toString();
            applicationId = intent.getStringExtra(
                    "com.android.browser.application_id");
        }
    }
}
