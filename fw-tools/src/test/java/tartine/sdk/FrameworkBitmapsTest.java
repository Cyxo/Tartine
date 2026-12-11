package tartine.sdk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Filesystem fixtures for the deterministic framework bitmap importer. */
class FrameworkBitmapsTest {

    @TempDir
    Path dir;

    @Test
    void importsOriginalBytesIdsQualifiersAndNinePatchNames() throws Exception {
        Path resources = dir.resolve("res");
        write(resources, "drawable-mdpi/icon.png", new byte[] {1, 2});
        write(resources, "drawable-nodpi/frame.9.png", new byte[] {3});
        write(resources, "mipmap-xxxhdpi/sym_def_app_icon.png", new byte[] {4});
        write(resources, "drawable-mdpi/vector.xml", new byte[] {5});
        write(resources, "raw/ignored.png", new byte[] {6});

        Path output = dir.resolve("out");
        FrameworkResources.ImportStats stats = FrameworkResources.importBitmaps(
                resources, output, FrameworkBitmapsTest::id);

        assertEquals(3, stats.resourceCount());
        assertEquals(3, stats.assetCount());
        assertArrayEquals(new byte[] {1, 2},
                Files.readAllBytes(output.resolve("drawable-mdpi/icon.png")));
        assertArrayEquals(new byte[] {3},
                Files.readAllBytes(output.resolve("drawable-nodpi/frame.9.png")));
        List<String> rows = indexRows(output);
        assertEquals(List.of(
                "01080041 drawable icon 160 mdpi drawable-mdpi/icon.png",
                "01080153 drawable frame 65535 nodpi drawable-nodpi/frame.9.png",
                "010d0000 mipmap sym_def_app_icon 640 xxxhdpi "
                        + "mipmap-xxxhdpi/sym_def_app_icon.png"), rows);
        assertFalse(Files.exists(output.resolve("drawable-mdpi/vector.xml")));
        assertFalse(Files.exists(output.resolve("raw/ignored.png")));

        FrameworkResources.ImportStats repeated = FrameworkResources.importBitmaps(
                resources, output, FrameworkBitmapsTest::id);
        assertEquals(stats, repeated);
        assertEquals(rows, indexRows(output));
    }

    @Test
    void regenerationRemovesAssetsNoLongerInTheIndex() throws Exception {
        Path resources = dir.resolve("res");
        Path output = dir.resolve("out");
        Path source = write(resources, "drawable-mdpi/icon.png", new byte[] {1});
        write(resources, "drawable-nodpi/frame.9.png", new byte[] {2});
        FrameworkResources.importBitmaps(resources, output, FrameworkBitmapsTest::id);

        Files.delete(source);
        FrameworkResources.importBitmaps(resources, output, FrameworkBitmapsTest::id);

        assertFalse(Files.exists(output.resolve("drawable-mdpi/icon.png")));
        assertTrue(Files.exists(output.resolve("drawable-nodpi/frame.9.png")));
        assertEquals(1, indexRows(output).size());
    }

    @Test
    void missingOrForeignFrameworkIdsFailTheImport() throws Exception {
        Path resources = dir.resolve("res");
        write(resources, "drawable-mdpi/icon.png", new byte[] {1});

        assertThrows(IOException.class, () -> FrameworkResources.importBitmaps(
                resources, dir.resolve("missing"), (type, name) -> 0));
        assertThrows(IOException.class, () -> FrameworkResources.importBitmaps(
                resources, dir.resolve("foreign"), (type, name) -> 0x7F040000L));
    }

    @Test
    void parsesEveryAndroidDensityQualifier() {
        assertEquals(0, FrameworkResources.density("-"));
        assertEquals(120, FrameworkResources.density("land-ldpi"));
        assertEquals(160, FrameworkResources.density("mdpi"));
        assertEquals(213, FrameworkResources.density("tvdpi"));
        assertEquals(240, FrameworkResources.density("hdpi"));
        assertEquals(320, FrameworkResources.density("xhdpi"));
        assertEquals(480, FrameworkResources.density("xxhdpi"));
        assertEquals(640, FrameworkResources.density("xxxhdpi"));
        assertEquals(0xFFFF, FrameworkResources.density("sw600dp-nodpi"));
        assertEquals(420, FrameworkResources.density("watch-420dpi"));
    }

    @Test
    void archiveCarriesCompiledXmlAndResourcesButNotBitmaps() throws Exception {
        Path linked = dir.resolve("linked.apk");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(linked))) {
            entry(out, "resources.arsc", new byte[] {9});
            entry(out, "res/drawable/vector.xml", new byte[] {1});
            entry(out, "res/drawable/icon.png", new byte[] {2});
            entry(out, "res/color/selector.xml", new byte[] {3});
            entry(out, "res/raw/sound.ogg", new byte[] {4});
            entry(out, "AndroidManifest.xml", new byte[] {5});
        }

        Path archive = dir.resolve("archive/framework-res.zip");
        FrameworkResources.ArchiveStats stats =
                FrameworkResources.importArchive(linked, archive);

        assertEquals(4, stats.entries());
        List<String> names = new ArrayList<>();
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                names.add(entries.nextElement().getName());
            }
        }
        assertEquals(List.of("res/color/selector.xml", "res/drawable/vector.xml",
                "res/raw/sound.ogg", "resources.arsc"), names);

        byte[] first = Files.readAllBytes(archive);
        FrameworkResources.importArchive(linked, archive);
        assertArrayEquals(first, Files.readAllBytes(archive));
    }

    private static void entry(ZipOutputStream out, String name, byte[] bytes)
            throws IOException {
        out.putNextEntry(new ZipEntry(name));
        out.write(bytes);
        out.closeEntry();
    }

    private static long id(String type, String name) {
        if ("drawable".equals(type) && "icon".equals(name)) {
            return 0x01080041L;
        }
        if ("drawable".equals(type) && "frame".equals(name)) {
            return 0x01080153L;
        }
        if ("mipmap".equals(type) && "sym_def_app_icon".equals(name)) {
            return 0x010D0000L;
        }
        return 0;
    }

    private static Path write(Path root, String relative, byte[] bytes)
            throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(Objects.requireNonNull(file.getParent()));
        return Files.write(file, bytes);
    }

    private static List<String> indexRows(Path output) throws IOException {
        return Files.readAllLines(output.resolve("index.txt")).stream()
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();
    }
}
