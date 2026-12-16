package android.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import android.content.Context;
import org.junit.jupiter.api.Test;

/** Legacy notification construction and latest-event content retention. */
class NotificationTest {

    @Test
    @SuppressWarnings("deprecation")
    void legacyConstructorAndLatestEventInfoRetainTheirFields() {
        Notification notification = new Notification(7, "ticker", 1234L);

        assertEquals(7, notification.icon);
        assertEquals("ticker", notification.tickerText);
        assertEquals(1234L, notification.when);

        notification.setLatestEventInfo(new Context(), "Title", "Text", null);

        assertEquals("Title", notification.extras.getCharSequence(
                Notification.EXTRA_TITLE));
        assertEquals("Text", notification.extras.getCharSequence(
                Notification.EXTRA_TEXT));
        assertNull(notification.contentIntent);
    }
}
