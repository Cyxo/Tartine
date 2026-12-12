package android.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.Clipboard;

/** Clipboard manager behavior over the text-only host seam. */
class ClipboardManagerTest {

    private ClipboardManager manager;
    private FakeClipboard host;

    @BeforeEach
    void resetClipboard() {
        Clipboard.configure(null);
        manager = new ClipboardManager(new Context());
        manager.clearPrimaryClip();
        host = new FakeClipboard();
        Clipboard.configure(host);
    }

    @AfterEach
    void uninstallHost() {
        Clipboard.configure(null);
        manager.clearPrimaryClip();
    }

    @Test
    void setPrimaryClipPublishesItsPlainText() {
        manager.setPrimaryClip(ClipData.newPlainText("label", "hello"));

        assertEquals("hello", host.getText());
        assertTrue(manager.hasPrimaryClip());
        assertEquals("hello",
                manager.getPrimaryClip().getItemAt(0).getText());
    }

    @Test
    void externalHostTextReadsBackAsPlainText() {
        host.setText("from another app");

        ClipData clip = manager.getPrimaryClip();

        assertEquals("from another app", clip.getItemAt(0).getText());
        assertEquals(ClipDescription.MIMETYPE_TEXT_PLAIN,
                clip.getDescription().getMimeType(0));
    }

    @Test
    void richClipSurvivesWhileItsPlainTextMatchesTheHost() {
        manager.setPrimaryClip(
                ClipData.newHtmlText("label", "hello", "<b>hello</b>"));

        ClipData clip = manager.getPrimaryClip();

        assertEquals("<b>hello</b>", clip.getItemAt(0).getHtmlText());
        assertEquals(ClipDescription.MIMETYPE_TEXT_HTML,
                clip.getDescription().getMimeType(0));
    }

    @Test
    void clearPrimaryClipEmptiesTheHost() {
        manager.setPrimaryClip(ClipData.newPlainText("label", "hello"));

        manager.clearPrimaryClip();

        assertNull(host.getText());
        assertFalse(manager.hasPrimaryClip());
        assertNull(manager.getText());
    }

    @Test
    void deprecatedTextApiRoundTripsThroughTheHost() {
        manager.setText("typed");

        assertEquals("typed", host.getText());
        assertEquals("typed", manager.getText().toString());
        assertTrue(manager.hasText());

        manager.setText(null);

        assertFalse(manager.hasText());
    }

    @Test
    void listenersFireForLocalChanges() {
        AtomicInteger changes = new AtomicInteger();
        ClipboardManager.OnPrimaryClipChangedListener listener =
                changes::incrementAndGet;
        manager.addPrimaryClipChangedListener(listener);
        try {
            manager.setPrimaryClip(ClipData.newPlainText("label", "hello"));
            manager.clearPrimaryClip();
        } finally {
            manager.removePrimaryClipChangedListener(listener);
        }

        assertEquals(2, changes.get());
    }

    @Test
    void withoutHostTheClipStaysInMemory() {
        Clipboard.configure(null);

        manager.setPrimaryClip(ClipData.newPlainText("label", "offline"));

        assertEquals("offline",
                manager.getPrimaryClip().getItemAt(0).getText());
        assertEquals("offline", manager.getText().toString());
    }

    @Test
    void settingNullClipIsRejected() {
        assertThrows(NullPointerException.class,
                () -> manager.setPrimaryClip(null));
    }

    @Test
    void descriptionFollowsTheCurrentClip() {
        manager.setPrimaryClip(ClipData.newPlainText("label", "hello"));

        assertSame(manager.getPrimaryClip().getDescription(),
                manager.getPrimaryClipDescription());
    }

    private static final class FakeClipboard implements Clipboard.Host {
        private String text;

        @Override
        public String getText() {
            return text;
        }

        @Override
        public void setText(String value) {
            text = value;
        }
    }
}
