package android.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.net.Uri;
import org.junit.jupiter.api.Test;

/** Clip payloads, descriptions and MIME matching. */
class ClipDataTest {

    @Test
    void plainTextClipCarriesOneTextItem() {
        ClipData clip = ClipData.newPlainText("label", "hello");

        assertEquals(1, clip.getItemCount());
        assertEquals("hello", clip.getItemAt(0).getText());
        assertEquals(ClipDescription.MIMETYPE_TEXT_PLAIN,
                clip.getDescription().getMimeType(0));
        assertEquals("label", clip.getDescription().getLabel());
    }

    @Test
    void htmlClipKeepsBothRepresentations() {
        ClipData clip = ClipData.newHtmlText("label", "hello", "<b>hello</b>");
        ClipData.Item item = clip.getItemAt(0);

        assertEquals("hello", item.getText());
        assertEquals("<b>hello</b>", item.getHtmlText());
        assertEquals("<b>hello</b>", item.coerceToHtmlText(null));
        assertEquals(ClipDescription.MIMETYPE_TEXT_HTML,
                clip.getDescription().getMimeType(0));
    }

    @Test
    void copyConstructorCopiesDescriptionAndItems() {
        ClipData original = ClipData.newPlainText("label", "one");
        original.addItem(new ClipData.Item("two"));

        ClipData copy = new ClipData(original);

        assertEquals(2, copy.getItemCount());
        assertEquals("two", copy.getItemAt(1).getText());
        assertEquals("label", copy.getDescription().getLabel());
        assertEquals(ClipDescription.MIMETYPE_TEXT_PLAIN,
                copy.getDescription().getMimeType(0));
    }

    @Test
    void rawUriItemCoercesToItsText() {
        Uri uri = Uri.parse("content://example/item");
        ClipData clip = ClipData.newRawUri("link", uri);

        assertSame(uri, clip.getItemAt(0).getUri());
        assertEquals("content://example/item",
                clip.getItemAt(0).coerceToText(null).toString());
        assertEquals(ClipDescription.MIMETYPE_TEXT_URILIST,
                clip.getDescription().getMimeType(0));
    }

    @Test
    void intentItemRoundTripsItsIntent() {
        Intent intent = new Intent("example.ACTION");
        ClipData clip = ClipData.newIntent("intent", intent);

        assertSame(intent, clip.getItemAt(0).getIntent());
        assertEquals(ClipDescription.MIMETYPE_TEXT_INTENT,
                clip.getDescription().getMimeType(0));
    }

    @Test
    void descriptionMatchesWildcardMimeTypes() {
        ClipDescription description = new ClipDescription("label",
                new String[] {ClipDescription.MIMETYPE_TEXT_PLAIN});

        assertTrue(description.hasMimeType("text/plain"));
        assertTrue(description.hasMimeType("text/*"));
        assertFalse(description.hasMimeType("image/png"));
        assertNull(description.filterMimeTypes("image/*"));
        assertEquals(1, description.filterMimeTypes("text/*").length);
    }

    @Test
    void compareMimeTypesHonorsWildcardsOnEitherSide() {
        assertTrue(ClipDescription.compareMimeTypes("text/plain", "text/*"));
        assertTrue(ClipDescription.compareMimeTypes("text/*", "text/plain"));
        assertTrue(ClipDescription.compareMimeTypes("*/*", "image/png"));
        assertFalse(ClipDescription.compareMimeTypes("text/plain", "text/html"));
        assertFalse(ClipDescription.compareMimeTypes(null, "text/plain"));
    }

    @Test
    void descriptionReportsStyledTextBeyondPlain() {
        assertTrue(new ClipDescription("html", new String[] {
                ClipDescription.MIMETYPE_TEXT_HTML}).isStyledText());
        assertFalse(new ClipDescription("plain", new String[] {
                ClipDescription.MIMETYPE_TEXT_PLAIN}).isStyledText());
    }
}
