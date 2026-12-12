package android.graphics;

import android.content.res.AssetManager;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.Arrays;
import tartine.fw.AppFiles;
import tartine.gfx.GfxBackend;
import tartine.gfx.GfxTypeface;

/**
 * AOSP {@code Typeface}: a font face plus style. The desktop shell resolves
 * the face lazily through the renderer seam ({@link GfxBackend}), so a
 * framework-only run can construct typefaces before a backend is installed.
 *
 * <p>Named families, generic {@code sans-serif}/{@code serif}/{@code
 * monospace} and their weight variants resolve through the host font manager;
 * app font resources and assets ({@code createFromAsset}, {@code
 * createFromFile}, {@code Resources.getFont}) are carried as font bytes and
 * loaded by the backend, so an app's bundled brand face renders instead of a
 * desktop substitute.
 */
public class Typeface {
    public static final int BOLD = 1;
    public static final int ITALIC = 2;
    public static final int BOLD_ITALIC = 3;

    public static final int NORMAL = 0;

    private static final Typeface INSTANCE = new Typeface(null, NORMAL, 400, null);

    public static final Typeface DEFAULT = INSTANCE;
    public static final Typeface DEFAULT_BOLD =
            new Typeface(null, BOLD, 700, null);
    public static final Typeface MONOSPACE =
            new Typeface("monospace", NORMAL, 400, null);
    public static final Typeface SANS_SERIF =
            new Typeface("sans-serif", NORMAL, 400, null);
    public static final Typeface SERIF =
            new Typeface("serif", NORMAL, 400, null);

    /** Style bits (BOLD/ITALIC) plus the resolved weight and family/data. */
    private final String familyName;
    private final int style;
    private final int weight;
    private final byte[] fontData;

    // Lazy seam resolution, keyed by backend and the preferred-family epoch.
    private static volatile long preferredGeneration;
    private GfxTypeface gfxTypeface;
    private GfxBackend gfxBackend;
    private long gfxGeneration = -1;

    private Typeface(String familyName, int style, int weight, byte[] fontData) {
        this.familyName = familyName;
        this.style = style & (BOLD | ITALIC);
        this.weight = weight;
        this.fontData = fontData;
    }

    /** Invalidates every resolved face after the host font list changes. */
    static void tartineInvalidatePreferred() {
        preferredGeneration++;
    }

    /**
     * Builds a typeface from embedded font bytes, or {@code null} when the
     * bytes are empty. Used by {@code Resources.getFont}.
     */
    public static Typeface tartineFromData(byte[] data) {
        return data == null || data.length == 0
                ? null : new Typeface(null, NORMAL, 400, data.clone());
    }

    public static Typeface create(Typeface family, int style) {
        Typeface base = family == null ? DEFAULT : family;
        int derivedWeight = (style & BOLD) != 0 ? 700 : base.weight;
        return new Typeface(base.familyName, style, derivedWeight,
                base.fontData);
    }

    /** API 28: {@code Typeface.create(family, weight, italic)}. */
    public static Typeface create(Typeface family, int weight, boolean italic) {
        Typeface base = family == null ? DEFAULT : family;
        int style = (italic ? ITALIC : 0) | (weight >= 700 ? BOLD : 0);
        return new Typeface(base.familyName, style, weight, base.fontData);
    }

    public static Typeface create(String familyName, int style) {
        String family = familyName == null || familyName.isEmpty()
                ? null : familyName.trim();
        int weight = weightForName(family, (style & BOLD) != 0 ? 700 : 400);
        return new Typeface(family, style, weight, null);
    }

    public static Typeface createFromAsset(AssetManager mgr, String path) {
        byte[] data = readAsset(mgr, path);
        return data == null ? null : new Typeface(null, NORMAL, 400, data);
    }

    public static Typeface createFromFile(File file) {
        if (file == null) {
            return null;
        }
        byte[] data = readFile(file);
        if (data == null) {
            data = readFile(resolveGuest(file.getPath()));
        }
        return data == null ? null : new Typeface(null, NORMAL, 400, data);
    }

    public static Typeface createFromFile(String path) {
        return path == null ? null : createFromFile(resolveGuest(path));
    }

    /** Hidden AOSP helper used by appcompat's pre-API-26 font loader. */
    public static Typeface createFromResources(AssetManager mgr, String path) {
        return createFromAsset(mgr, path);
    }

    public static Typeface defaultFromStyle(int style) {
        switch (style) {
            case BOLD:
                return DEFAULT_BOLD;
            default:
                return DEFAULT;
        }
    }

    public int getStyle() {
        return style;
    }

    public int getWeight() {
        return weight;
    }

    public final boolean isBold() {
        return (style & BOLD) != 0;
    }

    public final boolean isItalic() {
        return (style & ITALIC) != 0;
    }

    public final String getSystemFontFamilyName() {
        return familyName == null ? "sans-serif" : familyName;
    }

    /** Resolves the face through the installed backend (cached). */
    GfxTypeface tartineGfx() {
        GfxBackend backend = GfxBackend.get();
        long generation = preferredGeneration;
        if (gfxTypeface != null && gfxBackend == backend
                && gfxGeneration == generation) {
            return gfxTypeface;
        }
        GfxTypeface resolved = fontData != null
                ? backend.typefaceFromData(fontData)
                : backend.createTypeface(familyName, style,
                        Paint.tartineConfiguredFamilies());
        if (resolved == null) {
            resolved = backend.defaultTypeface(
                    Paint.tartineConfiguredFamilies());
        }
        gfxTypeface = resolved;
        gfxBackend = backend;
        gfxGeneration = generation;
        return resolved;
    }

    private static String path(String familyName) {
        return familyName == null ? "" : familyName;
    }

    /** Android's {@code sans-serif-*} suffix to a font weight. */
    private static int weightForName(String name, int fallback) {
        String value = path(name);
        if (value.contains("thin")) {
            return 100;
        }
        if (value.contains("extralight") || value.contains("extra-light")) {
            return 200;
        }
        if (value.contains("light")) {
            return 300;
        }
        if (value.contains("medium")) {
            return 500;
        }
        if (value.contains("semibold") || value.contains("semi-bold")
                || value.contains("demibold")) {
            return 600;
        }
        if (value.contains("extrabold") || value.contains("extra-bold")
                || value.contains("black")) {
            return 900;
        }
        if (value.contains("bold")) {
            return 700;
        }
        return fallback;
    }

    private static byte[] readAsset(AssetManager mgr, String path) {
        if (mgr == null || path == null) {
            return null;
        }
        try (InputStream in = mgr.open(path)) {
            return in.readAllBytes();
        } catch (IOException missing) {
            return null;
        }
    }

    private static byte[] readFile(File file) {
        if (file == null) {
            return null;
        }
        try {
            return Files.readAllBytes(file.toPath());
        } catch (IOException | RuntimeException missing) {
            return null;
        }
    }

    /** Maps a guest {@code /data/data/<pkg>/...} path to its host file. */
    private static File resolveGuest(String path) {
        if (path == null) {
            return null;
        }
        var resolved = AppFiles.resolveGuestPath(path);
        return resolved == null ? new File(path) : resolved.toFile();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Typeface)) {
            return false;
        }
        Typeface o = (Typeface) other;
        return style == o.style && weight == o.weight
                && java.util.Objects.equals(familyName, o.familyName)
                && Arrays.equals(fontData, o.fontData);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * style + weight)
                + java.util.Objects.hashCode(familyName)
                + Arrays.hashCode(fontData);
    }

    /** AOSP {@code Typeface.Builder}: builds a face from a font source. */
    public static final class Builder {
        private byte[] data;
        private int weight = 400;
        private boolean italic;

        public Builder(AssetManager mgr, String path) {
            data = readAsset(mgr, path);
        }

        public Builder(AssetManager mgr, String path, int ttcIndex) {
            this(mgr, path);
        }

        public Builder(File file) {
            data = readFile(file);
        }

        public Builder(String path) {
            this(resolveGuest(path));
        }

        public Builder(ByteBuffer buffer) {
            if (buffer != null && buffer.hasRemaining()) {
                data = new byte[buffer.remaining()];
                buffer.duplicate().get(data);
            }
        }

        public Builder(FileDescriptor fd) {
            // No descriptor-backed font source on the desktop shell.
            data = null;
        }

        public Builder setWeight(int newWeight) {
            weight = newWeight;
            return this;
        }

        public Builder setItalic(boolean isItalic) {
            italic = isItalic;
            return this;
        }

        public Builder setBold(boolean bold) {
            weight = bold ? 700 : 400;
            return this;
        }

        public Builder setTtcIndex(int ttcIndex) {
            return this;
        }

        public Builder setFontVariationSettings(String variationSettings) {
            return this;
        }

        public Builder setFallback(Typeface fallback) {
            return this;
        }

        public Typeface build() {
            if (data == null || data.length == 0) {
                return DEFAULT;
            }
            int style = italic ? ITALIC : 0;
            return new Typeface(null, style, weight, data);
        }
    }
}
