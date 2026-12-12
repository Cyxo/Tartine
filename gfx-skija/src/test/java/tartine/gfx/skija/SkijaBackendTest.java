package tartine.gfx.skija;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.FontEdging;
import io.github.humbleui.skija.FontMgr;
import io.github.humbleui.skija.FontStyle;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.Surface;
import io.github.humbleui.skija.TextBlob;
import io.github.humbleui.skija.TextLine;
import io.github.humbleui.skija.Typeface;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tartine.gfx.GfxFont;
import tartine.gfx.GfxPaint;
import tartine.gfx.GfxTypeface;

/**
 * The renderer's font fallback: a machine with none of the requested desktop
 * families still gets the bundled Roboto face instead of {@code null}, so a
 * text draw cannot fail just because the host is missing fonts.
 *
 * <p>Every case here drives the Skija native text stack, so the class is
 * skipped when that library cannot load (a headless host without the matching
 * platform artifact): there is nothing meaningful to assert and it must not
 * fail the build.
 */
class SkijaBackendTest {

    private static final int SURFACE_WIDTH = 192;
    private static final int SURFACE_HEIGHT = 96;
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;

    /**
     * Skips the class when the Skija native font/GL stack is unavailable.
     * {@link FontMgr#getDefault()} forces the native library to load and the
     * platform font manager to initialize; a host without the natives throws
     * a {@link LinkageError} here, which the other tests would otherwise turn
     * into a hard failure.
     */
    @BeforeAll
    static void requireSkijaNativeStack() {
        assumeTrue(skijaNativeStackLoads(),
                "Skija native font/GL stack unavailable on this host");
    }

    private static boolean skijaNativeStackLoads() {
        try {
            return FontMgr.getDefault() != null;
        } catch (LinkageError | RuntimeException unavailable) {
            return false;
        }
    }

    @Test
    void missingFamiliesFallBackToBundledRoboto() {
        SkijaBackend backend = new SkijaBackend();

        GfxTypeface resolved = backend.defaultTypeface(new String[] {
                "Tartine No Such Family", "Also Not Installed 42"});

        assertNotNull(resolved);
        SkijaTypeface typeface =
                assertInstanceOf(SkijaTypeface.class, resolved);
        assertEquals("Roboto", typeface.typeface().getFamilyName());

        GfxFont font = backend.newFont(resolved, 16f, false);
        try {
            assertTrue(font.measureTextWidth("Tartine") > 0);
        } finally {
            font.close();
        }
    }

    @Test
    void nullAndEmptyFamilyListsAlsoUseTheFallback() {
        SkijaBackend backend = new SkijaBackend();

        GfxTypeface forNull = backend.defaultTypeface(null);
        GfxTypeface forEmpty = backend.defaultTypeface(new String[0]);

        assertNotNull(forNull);
        assertNotNull(forEmpty);
        assertEquals("Roboto", ((SkijaTypeface) forNull).typeface()
                .getFamilyName());
        assertSame(((SkijaTypeface) forNull).typeface(),
                ((SkijaTypeface) forEmpty).typeface());
    }

    @Test
    void typefaceFromDataLoadsBundledFont() throws Exception {
        SkijaBackend backend = new SkijaBackend();
        byte[] bytes;
        try (var input = SkijaBackend.class.getResourceAsStream(
                SkijaBackend.FALLBACK_FONT_RESOURCE)) {
            assertNotNull(input);
            bytes = input.readAllBytes();
        }

        GfxTypeface resolved = backend.typefaceFromData(bytes);

        assertNotNull(resolved);
        assertEquals("Roboto", ((SkijaTypeface) resolved).typeface()
                .getFamilyName());
        GfxFont font = backend.newFont(resolved, 16f, false);
        try {
            assertTrue(font.measureTextWidth("Tartine") > 0);
        } finally {
            font.close();
        }
        assertNull(backend.typefaceFromData(null));
        assertNull(backend.typefaceFromData(new byte[0]));
    }

    @Test
    void createTypefaceResolvesGenericFamilies() {
        SkijaBackend backend = new SkijaBackend();

        GfxTypeface resolved = backend.createTypeface("sans-serif-medium", 0,
                new String[] {"Tartine No Such Family"});

        assertNotNull(resolved);
        assertEquals("Roboto", ((SkijaTypeface) resolved).typeface()
                .getFamilyName());
    }

    @Test
    void subpixelOffRoundsEachGlyphAdvanceToAnInteger() {
        SkijaBackend backend = new SkijaBackend();
        GfxTypeface resolved = backend.defaultTypeface(new String[] {
                "Tartine No Such Family"});

        GfxFont subpixel = backend.newFont(resolved, 48f, true);
        GfxFont integerAdvances = backend.newFont(resolved, 48f, false);
        try {
            // Subpixel positioning off rounds each glyph advance to the
            // nearest integer before summing, so a single-glyph advance is an
            // integer and a two-glyph total is the two advances summed (not
            // the total rounded once). Only same-font quantities are
            // compared: the exact advance depends on the host font stack, and
            // an earlier version compared it against the subpixel width while
            // assuming the rounding direction, which flaked across hosts.
            float roundedSingle = integerAdvances.measureTextWidth("W");
            float roundedDouble = integerAdvances.measureTextWidth("WW");
            assertTrue(roundedSingle == Math.round(roundedSingle),
                    "expected an integer glyph advance, got " + roundedSingle);
            assertEquals(2f * roundedSingle, roundedDouble, 0f,
                    "the total is the per-glyph advances summed");

            // The subpixel path keeps and sums the raw advances.
            float rawSingle = subpixel.measureTextWidth("W");
            assertEquals(2f * rawSingle, subpixel.measureTextWidth("WW"),
                    1e-3f, "the subpixel path sums the raw advances");
        } finally {
            subpixel.close();
            integerAdvances.close();
        }
    }

    @Test
    void emojiUsesHostFallbackForMeasurementAndDrawing() {
        String text = "A😀B";
        try (Typeface emoji = FontMgr.getDefault().matchFamilyStyleCharacter(
                null, FontStyle.NORMAL, null, 0x1F600)) {
            assumeTrue(emoji != null,
                    "No host font provides the emoji test character");
        }

        SkijaBackend backend = new SkijaBackend();
        SkijaTypeface primaryTypeface = assertInstanceOf(SkijaTypeface.class,
                backend.defaultTypeface(new String[] {
                        "Tartine No Such Family"}));
        try (SkijaFont actual = (SkijaFont) backend.newFont(
                primaryTypeface, 48f, false);
                Font primary = new Font(primaryTypeface.typeface(), 48f)) {
            primary.setSubpixel(false);
            primary.setEdging(FontEdging.ANTI_ALIAS);
            try (TextLine expected = TextLine.make(text, primary)) {
                short[] glyphs = expected.getGlyphs();
                assertTrue(glyphs.length > 0);
                for (short glyph : glyphs) {
                    assertTrue(glyph != 0,
                            "host shaping left a missing glyph in " + text);
                }
                assertEquals(expected.getWidth(),
                        actual.measureTextWidth(text), 0.0f);
                try (TextBlob blob = expected.getTextBlob()) {
                    assertNotNull(blob);
                    assertEquals(SkijaMappings.rect(blob.getTightBounds()),
                            actual.measureText(text));
                }
                assertArrayEquals(drawDirect(expected),
                        drawThroughSeam(actual, text),
                        "drawText must use the same host-fallback glyphs "
                                + "and positions as measurement");
            }
        }
    }

    private static int[] drawDirect(TextLine line) {
        Surface raw = Surface.makeRasterN32Premul(
                SURFACE_WIDTH, SURFACE_HEIGHT);
        try (SkijaSurface surface = new SkijaSurface(raw);
                Paint paint = new Paint()) {
            paint.setColor(WHITE);
            paint.setAntiAlias(true);
            raw.getCanvas().drawColor(BLACK);
            raw.getCanvas().drawTextLine(line, 8f, 64f, paint);
            return surface.readPixels();
        }
    }

    private static int[] drawThroughSeam(SkijaFont font, String text) {
        SkijaBackend backend = new SkijaBackend();
        try (SkijaSurface surface = (SkijaSurface) backend.createSurface(
                SURFACE_WIDTH, SURFACE_HEIGHT)) {
            surface.getCanvas().drawColor(BLACK);
            surface.getCanvas().drawText(text, 8f, 64f, font,
                    new GfxPaint(WHITE, true, null, 0.0f));
            return surface.readPixels();
        }
    }

    @Test
    void usingTheFallbackIsLogged() {
        Logger skijaLogger = Logger.getLogger(SkijaBackend.class.getName());
        List<LogRecord> records = new ArrayList<>();
        Handler capture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        skijaLogger.addHandler(capture);
        try {
            SkijaBackend backend = new SkijaBackend();
            backend.defaultTypeface(new String[] {"Tartine No Such Family"});
        } finally {
            skijaLogger.removeHandler(capture);
        }

        boolean found = records.stream().anyMatch(record -> String
                .valueOf(record.getMessage())
                .contains("font: using bundled Roboto fallback"));
        assertTrue(found, records.toString());
    }
}
