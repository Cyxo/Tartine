package android.view.inputmethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.text.InputType;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** AOSP initial surrounding-text snapshots supplied to input methods. */
class EditorInfoTest {

    @Test
    void exposesTextAndSelectionAroundTheInitialCursor() {
        EditorInfo info = new EditorInfo();
        info.initialSelStart = 3;
        info.initialSelEnd = 6;
        info.setInitialSurroundingText(new StringBuilder("0123456789"));

        assertEquals("12", info.getInitialTextBeforeCursor(2, 0));
        assertEquals("345", info.getInitialSelectedText(0));
        assertEquals("67", info.getInitialTextAfterCursor(2, 0));

        SurroundingText surrounding = info.getInitialSurroundingText(2, 2, 0);
        assertEquals("1234567", surrounding.getText().toString());
        assertEquals(2, surrounding.getSelectionStart());
        assertEquals(5, surrounding.getSelectionEnd());
        assertEquals(1, surrounding.getOffset());
    }

    @Test
    void subTextOffsetsArePreservedAndReversedSelectionsAreNormalized() {
        EditorInfo info = new EditorInfo();
        info.initialSelStart = 5;
        info.initialSelEnd = 4;
        info.setInitialSurroundingSubText("34567", 3);

        SurroundingText surrounding = info.getInitialSurroundingText(5, 5, 0);
        assertEquals("34567", surrounding.getText());
        assertEquals(1, surrounding.getSelectionStart());
        assertEquals(2, surrounding.getSelectionEnd());
        assertEquals(3, surrounding.getOffset());
        assertEquals("4", info.getInitialSelectedText(0));
    }

    @Test
    void passwordsAndInvalidSelectionsExposeNoSurroundingText() {
        EditorInfo password = new EditorInfo();
        password.inputType = InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        password.setInitialSurroundingText("secret");
        assertNull(password.getInitialTextBeforeCursor(6, 0));

        EditorInfo invalid = new EditorInfo();
        invalid.initialSelStart = -1;
        invalid.initialSelEnd = -1;
        invalid.setInitialSurroundingText("text");
        assertNull(invalid.getInitialSelectedText(0));
        assertNull(invalid.getInitialSurroundingText(1, 1, 0));
        assertThrows(NullPointerException.class,
                () -> invalid.setInitialSurroundingText(null));
        assertThrows(IllegalArgumentException.class,
                () -> invalid.getInitialSurroundingText(-1, 0, 0));
    }

    @Test
    void editorCapabilitiesRoundTrip() {
        EditorInfo info = new EditorInfo();
        assertFalse(info.isStylusHandwritingEnabled());
        assertTrue(info.isWritingToolsEnabled());
        assertTrue(info.getSupportedHandwritingGestures().isEmpty());

        info.setStylusHandwritingEnabled(true);
        info.setWritingToolsEnabled(false);
        info.setInitialToolType(3);
        info.setSupportedHandwritingGestures(
                List.of(HandwritingGesture.class));
        info.setSupportedHandwritingGesturePreviews(
                Set.of(PreviewableHandwritingGesture.class));

        assertTrue(info.isStylusHandwritingEnabled());
        assertFalse(info.isWritingToolsEnabled());
        assertEquals(3, info.getInitialToolType());
        assertEquals(List.of(HandwritingGesture.class),
                info.getSupportedHandwritingGestures());
        assertEquals(Set.of(PreviewableHandwritingGesture.class),
                info.getSupportedHandwritingGesturePreviews());
    }

    @Test
    void longTextIsBoundedWithoutTruncatingTheCursorContext() {
        EditorInfo info = new EditorInfo();
        info.initialSelStart = 1500;
        info.initialSelEnd = 1500;
        info.setInitialSurroundingText("a".repeat(3000));

        SurroundingText surrounding = info.getInitialSurroundingText(
                3000, 3000, 0);
        assertEquals(EditorInfo.MEMORY_EFFICIENT_TEXT_LENGTH,
                surrounding.getText().length());
        assertEquals(1500, surrounding.getSelectionStart());
        assertEquals(1500, surrounding.getSelectionEnd());
        assertEquals(0, surrounding.getOffset());
    }
}
