package tartine.gfx.skija;

import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.FontEdging;
import io.github.humbleui.skija.FontMetrics;
import io.github.humbleui.skija.FontMgr;
import io.github.humbleui.skija.TextBlob;
import io.github.humbleui.skija.TextLine;
import io.github.humbleui.skija.Typeface;
import io.github.humbleui.skija.shaper.Shaper;
import tartine.gfx.GfxFont;
import tartine.gfx.GfxFontMetrics;
import tartine.gfx.GfxRect;

/**
 * Skija font: owns one native {@link Font} for a fixed typeface and size and
 * releases it on {@link #close()}. The framework's Paint caches this object,
 * so repeated measurements reuse the native font instead of allocating a new
 * one per call. Text is shaped with HarfBuzz and the host font manager, which
 * supplies native emoji fallback without replacing the primary text face.
 */
final class SkijaFont implements GfxFont {

    private final Font font;
    private final Shaper shaper;
    private String cachedText;
    private TextLine cachedLine;

    SkijaFont(Typeface typeface, float size, boolean subpixel) {
        font = new Font(typeface, size);
        // AOSP stores SUBPIXEL_TEXT_FLAG in the native SkFont and uses it for
        // both positioning and the edging fallback; mirror it here so the
        // draw path and the measurement path agree.
        font.setSubpixel(subpixel);
        font.setEdging(subpixel ? FontEdging.SUBPIXEL_ANTI_ALIAS
                : FontEdging.ANTI_ALIAS);
        shaper = Shaper.makeShapeDontWrapOrReorder(FontMgr.getDefault());
    }

    /**
     * Shapes one unwrapped line, retaining the latest result for the usual
     * measure-then-draw sequence. The host font manager resolves whole
     * grapheme clusters, including emoji sequences, before HarfBuzz shaping.
     */
    TextLine textLine(String text) {
        if (!text.equals(cachedText)) {
            TextLine shaped = shaper.shapeLine(text, font);
            if (cachedLine != null) {
                cachedLine.close();
            }
            cachedText = text;
            cachedLine = shaped;
        }
        return cachedLine;
    }

    @Override
    public GfxFontMetrics getMetrics() {
        FontMetrics metrics = font.getMetrics();
        return new GfxFontMetrics(metrics._top, metrics._ascent,
                metrics._descent, metrics._bottom, metrics._leading);
    }

    @Override
    public float measureTextWidth(String text) {
        return text.isEmpty() ? 0.0f : textLine(text).getWidth();
    }

    @Override
    public GfxRect measureText(String text) {
        if (text.isEmpty()) {
            return GfxRect.empty();
        }
        try (TextBlob blob = textLine(text).getTextBlob()) {
            return blob == null ? GfxRect.empty()
                    : SkijaMappings.rect(blob.getTightBounds());
        }
    }

    @Override
    public void close() {
        if (cachedLine != null) {
            cachedLine.close();
            cachedLine = null;
            cachedText = null;
        }
        shaper.close();
        font.close();
    }
}
