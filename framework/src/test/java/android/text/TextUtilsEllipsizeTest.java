package android.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.graphics.Paint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxBackend;
import tartine.gfx.testing.RecordingBackend;

/**
 * {@code TextUtils.ellipsize} over the recording backend's deterministic
 * 6-pixel glyphs: text that fits is returned untouched, otherwise the
 * ellipsis lands at the requested edge, the removed range is reported, and
 * {@code preserveLength} keeps offsets stable with zero-width fillers.
 */
class TextUtilsEllipsizeTest {

    /** The horizontal ellipsis {@code TextUtils.ellipsize} appends. */
    private static final String ELLIPSIS = "\u2026"; // horizontal ellipsis

    /** The zero-width filler a preserve-length result pads with. */
    private static final char FILLER = '\uFEFF'; // zero-width no-break space

    private RecordingBackend backend;

    @BeforeEach
    void installBackend() {
        GfxBackend.uninstall();
        backend = new RecordingBackend();
        GfxBackend.install(backend);
        Paint.tartineSetPreferredFamilies(null);
    }

    @AfterEach
    void uninstallBackend() {
        GfxBackend.uninstall();
    }

    private TextPaint paint() {
        TextPaint paint = new TextPaint();
        paint.setTextSize(14.0f);
        return paint;
    }

    @Test
    void fittingTextIsReturnedUnchanged() {
        String text = "abc";

        // 18px fits exactly in 18.
        assertSame(text, TextUtils.ellipsize(text, paint(), 18.0f,
                TextUtils.TruncateAt.END));
        assertSame(text, TextUtils.ellipsize(text, paint(), 40.0f,
                TextUtils.TruncateAt.MIDDLE));
    }

    @Test
    void endKeepsThePrefix() {
        // 36px text, 24px frame, 6px ellipsis -> 18px of "abc".
        assertEquals("abc" + ELLIPSIS, TextUtils.ellipsize("abcdef", paint(),
                24.0f, TextUtils.TruncateAt.END).toString());
    }

    @Test
    void endBacksOffTrailingSpace() {
        // 30px text, 24px frame -> "ab c" would fill exactly, but the
        // trailing space is trimmed before the ellipsis is appended.
        assertEquals("ab" + ELLIPSIS, TextUtils.ellipsize("ab cd", paint(),
                24.0f, TextUtils.TruncateAt.END).toString());
    }

    @Test
    void startKeepsTheSuffix() {
        assertEquals(ELLIPSIS + "def", TextUtils.ellipsize("abcdef", paint(),
                24.0f, TextUtils.TruncateAt.START).toString());
    }

    @Test
    void middleKeepsBothEdges() {
        // 60px text, 36px frame: half the 30px remainder anchors the tail
        // ("ij"), the other half the head ("abc").
        assertEquals("abc" + ELLIPSIS + "ij",
                TextUtils.ellipsize("abcdefghij", paint(), 36.0f,
                        TextUtils.TruncateAt.MIDDLE).toString());
    }

    @Test
    void anEllipsisWiderThanTheFrameDropsEverything() {
        assertEquals("", TextUtils.ellipsize("abcdef", paint(), 5.0f,
                TextUtils.TruncateAt.END).toString());
    }

    @Test
    void callbackReceivesTheRemovedRange() {
        int[] range = new int[2];

        TextUtils.ellipsize("abcdef", paint(), 24.0f, TextUtils.TruncateAt.END,
                false, (start, end) -> {
                    range[0] = start;
                    range[1] = end;
                });

        assertEquals(3, range[0]);
        assertEquals(6, range[1]);
    }

    @Test
    void preserveLengthPadsWithZeroWidthFillers() {
        CharSequence result = TextUtils.ellipsize("abcdef", paint(), 24.0f,
                TextUtils.TruncateAt.END, true, null);

        assertEquals(6, result.length());
        assertEquals("abc" + ELLIPSIS + FILLER + FILLER, result.toString());
    }

    @Test
    void spannedTextStaysSpanned() {
        CharSequence result = TextUtils.ellipsize(new SpannableString("abcdef"),
                paint(), 24.0f, TextUtils.TruncateAt.END);

        assertInstanceOf(Spanned.class, result);
        assertEquals("abc" + ELLIPSIS, result.toString());
    }

    @Test
    void fitReportsNoRemovedRange() {
        boolean[] called = new boolean[1];

        TextUtils.ellipsize("ab", paint(), 30.0f, TextUtils.TruncateAt.END,
                false, (start, end) -> {
                    called[0] = true;
                    assertEquals(0, start);
                    assertEquals(0, end);
                });

        assertTrue(called[0]);
    }
}
