package android.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.res.AssetManager;
import android.content.res.Resources;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;

/**
 * The shell Typeface mapping. AOSP Typeface is native-backed; the desktop
 * shell keeps the Java-facing style/weight contract, resolves named families
 * through the renderer seam, and carries bundled font bytes for the
 * asset/file/font-resource factories. Source:
 * aosp-mirror/platform_frameworks_base graphics/java/android/graphics/
 * Typeface.java.
 */
class TypefaceTest {

    @Test
    void defaultFaceIsNormalStyle() {
        assertEquals(Typeface.NORMAL, Typeface.DEFAULT.getStyle());
        assertFalse(Typeface.DEFAULT.isBold());
        assertFalse(Typeface.DEFAULT.isItalic());
        assertEquals("sans-serif", Typeface.DEFAULT.getSystemFontFamilyName());
    }

    @Test
    void styleFactoriesSetTheStyleBits() {
        Typeface bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD);
        assertEquals(Typeface.BOLD, bold.getStyle());
        assertTrue(bold.isBold());
        assertFalse(bold.isItalic());

        Typeface boldItalic = Typeface.create(Typeface.DEFAULT,
                Typeface.BOLD | Typeface.ITALIC);
        assertEquals(Typeface.BOLD | Typeface.ITALIC, boldItalic.getStyle());
        assertTrue(boldItalic.isBold());
        assertTrue(boldItalic.isItalic());

        Typeface fromNullFamily = Typeface.create((Typeface) null,
                Typeface.BOLD);
        assertEquals(Typeface.BOLD, fromNullFamily.getStyle());

        Typeface named = Typeface.create("serif", Typeface.ITALIC);
        assertEquals(Typeface.ITALIC, named.getStyle());
        assertTrue(named.isItalic());
    }

    @Test
    void namedWeightsFollowTheSansSerifSuffix() {
        assertEquals(100, Typeface.create("sans-serif-thin", Typeface.NORMAL)
                .getWeight());
        assertEquals(500, Typeface.create("sans-serif-medium", Typeface.NORMAL)
                .getWeight());
        assertEquals(900, Typeface.create("sans-serif-black", Typeface.NORMAL)
                .getWeight());
        assertEquals(700, Typeface.create("sans-serif", Typeface.BOLD)
                .getWeight());
    }

    @Test
    void weightAndItalicFactory() {
        Typeface mediumItalic = Typeface.create(Typeface.DEFAULT, 500, true);

        assertEquals(500, mediumItalic.getWeight());
        assertTrue(mediumItalic.isItalic());
        assertFalse(mediumItalic.isBold());
    }

    @Test
    void defaultFromStyleUsesTheSharedInstances() {
        assertSame(Typeface.DEFAULT_BOLD,
                Typeface.defaultFromStyle(Typeface.BOLD));
        assertSame(Typeface.DEFAULT,
                Typeface.defaultFromStyle(Typeface.NORMAL));
        assertSame(Typeface.DEFAULT,
                Typeface.defaultFromStyle(Typeface.ITALIC));
    }

    @Test
    void assetAndFileFactoriesAnswerNullOnMissingInput() {
        assertNull(Typeface.createFromAsset(null, "fonts/test.ttf"));
        assertNull(Typeface.createFromFile((File) null));
        assertNull(Typeface.createFromFile((String) null));
    }

    @Test
    void assetFactoryReadsPackagedAssetBytes() {
        FakeAppResourceHost host = new FakeAppResourceHost();
        host.putAsset("assets/fonts/test.ttf", new byte[] {1, 2, 3, 4});
        AppResources.install(host);
        try {
            AssetManager assets = new Resources().getAssets();
            Typeface face = Typeface.createFromAsset(assets, "fonts/test.ttf");

            assertNotNull(face);
            assertNotSame(Typeface.DEFAULT, face);
        } finally {
            AppResources.install(null);
        }
    }

    @Test
    void fileFactoryReadsFontBytes(@TempDir Path directory) throws Exception {
        Path font = directory.resolve("brand.ttf");
        Files.write(font, new byte[] {5, 6, 7});

        Typeface face = Typeface.createFromFile(font.toFile());

        assertNotNull(face);
        assertNotSame(Typeface.DEFAULT, face);
    }

    @Test
    void builderCarriesWeightAndItalic(@TempDir Path directory)
            throws Exception {
        Path font = directory.resolve("brand.ttf");
        Files.write(font, new byte[] {9, 8, 7});

        Typeface face = new Typeface.Builder(font.toFile())
                .setWeight(600)
                .setItalic(true)
                .build();

        assertNotSame(Typeface.DEFAULT, face);
        assertEquals(600, face.getWeight());
        assertTrue(face.isItalic());
    }

    @Test
    void equalityFollowsStyleAndWeight() {
        Typeface a = Typeface.create(Typeface.DEFAULT, Typeface.BOLD);
        Typeface b = Typeface.create(Typeface.DEFAULT, Typeface.BOLD);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, Typeface.DEFAULT);
        assertNotEquals(Typeface.DEFAULT, Typeface.DEFAULT_BOLD);
        assertNotEquals(a, null);
    }
}
