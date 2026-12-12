package tartine.gfx.skija;

import io.github.humbleui.skija.Bitmap;
import io.github.humbleui.skija.Data;
import io.github.humbleui.skija.FontMgr;
import io.github.humbleui.skija.FontSlant;
import io.github.humbleui.skija.FontStyle;
import io.github.humbleui.skija.FontWidth;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.Surface;
import io.github.humbleui.skija.Typeface;
import java.io.IOException;
import java.io.InputStream;
import java.util.logging.Logger;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxFont;
import tartine.gfx.GfxImage;
import tartine.gfx.GfxPictureRecorder;
import tartine.gfx.GfxSurface;
import tartine.gfx.GfxTypeface;

/**
 * Skija backend: the process-wide adapter installed at boot. Every native
 * object it creates is wrapped in a seam type; the framework never sees a
 * {@code io.github.humbleui} type.
 */
public final class SkijaBackend implements GfxBackend {
    private static final Logger log = Logger.getLogger(SkijaBackend.class.getName());

    /**
     * Bundled fallback face: Roboto 2.138 (Apache-2.0, see THIRD-PARTY.md),
     * used when none of the requested host families exists. Keeping a real
     * face on the classpath means a text draw never fails just because the
     * machine has none of the configured desktop fonts.
     */
    static final String FALLBACK_FONT_RESOURCE =
            "/tartine/fonts/Roboto-Regular.ttf";

    /** Loaded once and shared; typefaces live for the process lifetime. */
    private static Typeface fallbackTypeface;

    public SkijaBackend() {
    }

    @Override
    public GfxSurface createSurface(int width, int height) {
        return new SkijaSurface(Surface.makeRasterN32Premul(width, height));
    }

    @Override
    public GfxSurface createSurface(GfxImage image) {
        if (!(image instanceof SkijaImage)) {
            throw new IllegalArgumentException(
                    "Tartine: SkijaBackend requires a SkijaImage");
        }
        return ((SkijaImage) image).createSurface();
    }

    @Override
    public GfxImage createImage(int width, int height) {
        Bitmap bitmap = new Bitmap();
        if (!bitmap.allocN32Pixels(width, height, false)) {
            bitmap.close();
            throw new IllegalArgumentException(
                    "Tartine: cannot allocate a " + width + "x" + height
                            + " bitmap");
        }
        return new SkijaImage(bitmap);
    }

    @Override
    public GfxPictureRecorder newPictureRecorder() {
        return new SkijaPictureRecorder();
    }

    @Override
    public GfxTypeface defaultTypeface(String[] preferredFamilies) {
        FontMgr manager = FontMgr.getDefault();
        if (preferredFamilies != null) {
            for (String family : preferredFamilies) {
                if (family == null || family.isBlank()) {
                    continue;
                }
                Typeface found = manager.matchFamilyStyle(family,
                        FontStyle.NORMAL);
                if (found != null) {
                    return new SkijaTypeface(found);
                }
            }
        }
        Typeface fallback = fallbackTypeface();
        // Framework code caches the resolved typeface (Paint), so this is a
        // rare line; it tells a probing user why their configured families
        // did not take effect.
        log.info("font: using bundled Roboto fallback (no requested host family installed)");
        return new SkijaTypeface(fallback);
    }

    /** Loads the bundled Roboto face once; fails loudly if it is broken. */
    private static synchronized Typeface fallbackTypeface() {
        if (fallbackTypeface == null) {
            byte[] bytes;
            try (InputStream in = SkijaBackend.class.getResourceAsStream(
                    FALLBACK_FONT_RESOURCE)) {
                if (in == null) {
                    throw new IllegalStateException(
                            "Tartine: bundled fallback font is missing: "
                                    + FALLBACK_FONT_RESOURCE);
                }
                bytes = in.readAllBytes();
            } catch (IOException failure) {
                throw new IllegalStateException(
                        "Tartine: cannot read bundled fallback font: "
                                + FALLBACK_FONT_RESOURCE, failure);
            }
            Typeface loaded = FontMgr.getDefault()
                    .makeFromData(Data.makeFromBytes(bytes));
            if (loaded == null) {
                throw new IllegalStateException(
                        "Tartine: bundled fallback font is not a readable "
                                + "typeface: " + FALLBACK_FONT_RESOURCE);
            }
            fallbackTypeface = loaded;
        }
        return fallbackTypeface;
    }

    @Override
    public GfxTypeface createTypeface(String familyName, int style,
            String[] fallbackFamilies) {
        FontMgr manager = FontMgr.getDefault();
        String name = familyName == null ? "" : familyName.trim();
        int weight = weightForName(name, (style & 1) != 0 ? 700 : 400);
        int width = name.startsWith("sans-serif-condensed")
                ? FontWidth.CONDENSED : FontWidth.NORMAL;
        FontStyle fontStyle = new FontStyle(weight, width,
                (style & 2) != 0 ? FontSlant.ITALIC : FontSlant.UPRIGHT);
        String family = hostFamily(name);
        Typeface found = family == null ? null
                : manager.matchFamilyStyle(family, fontStyle);
        if (found == null && family == null) {
            found = matchPreferred(manager, fallbackFamilies, fontStyle);
        }
        if (found == null) {
            found = fallbackTypeface();
        }
        return new SkijaTypeface(found);
    }

    /** First installed family from the configured list, or null. */
    private static Typeface matchPreferred(FontMgr manager,
            String[] preferredFamilies, FontStyle style) {
        if (preferredFamilies != null) {
            for (String family : preferredFamilies) {
                if (family == null || family.isBlank()) {
                    continue;
                }
                Typeface found = manager.matchFamilyStyle(family, style);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The host family a name maps to, or null for the generic default
     * ({@code sans-serif} and its weight/condensed variants), which resolves
     * through the configured preferred families instead.
     */
    private static String hostFamily(String name) {
        if (name.isEmpty() || name.startsWith("sans-serif")
                || name.equals("default") || name.equals("system-ui")
                || name.equals("cursive") || name.equals("casual")) {
            return null;
        }
        if (name.equals("serif")) {
            return "serif";
        }
        if (name.equals("monospace")) {
            return "monospace";
        }
        return name;
    }

    /** Android's {@code sans-serif-*} weight suffix to a font weight. */
    private static int weightForName(String name, int fallback) {
        if (name.contains("thin")) {
            return 100;
        }
        if (name.contains("extralight") || name.contains("extra-light")) {
            return 200;
        }
        if (name.contains("light")) {
            return 300;
        }
        if (name.contains("medium")) {
            return 500;
        }
        if (name.contains("semibold") || name.contains("semi-bold")
                || name.contains("demibold")) {
            return 600;
        }
        if (name.contains("extrabold") || name.contains("extra-bold")
                || name.contains("black")) {
            return 900;
        }
        if (name.contains("bold")) {
            return 700;
        }
        return fallback;
    }

    @Override
    public GfxTypeface typefaceFromData(byte[] data) {
        if (data == null || data.length == 0) {
            return null;
        }
        try (Data font = Data.makeFromBytes(data)) {
            Typeface loaded = FontMgr.getDefault().makeFromData(font);
            return loaded == null ? null : new SkijaTypeface(loaded);
        }
    }

    @Override
    public GfxFont newFont(GfxTypeface typeface, float size, boolean subpixel) {
        if (!(typeface instanceof SkijaTypeface)) {
            throw new IllegalArgumentException(
                    "Tartine: SkijaBackend.newFont requires a SkijaTypeface");
        }
        return new SkijaFont(((SkijaTypeface) typeface).typeface(), size,
                subpixel);
    }

    @Override
    public GfxImage decodeImage(byte[] encoded) {
        if (encoded == null) {
            return null;
        }
        Image image = Image.makeFromEncoded(encoded);
        return image == null ? null : new SkijaImage(image);
    }
}
