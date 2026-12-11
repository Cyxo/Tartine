package tartine.sdk;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import tartine.apk.ResourceTable;

/**
 * Imports AOSP framework resources for the runtime.
 *
 * <p>Two committed outputs come from one aapt2 compile+link of the local API 36
 * SDK {@code data/res}:
 *
 * <ul>
 *   <li>{@code framework-bitmaps/}: every original bitmap asset plus the
 *       deterministic runtime index (the historical baseline), and</li>
 *   <li>{@code framework-res/framework-res.zip}: the linked
 *       {@code resources.arsc} plus every non-bitmap compiled resource entry
 *       (drawable/color/layout/xml/menu/anim/animator/interpolator/transition
 *       XML and {@code res/raw}). Bitmaps are omitted because the bitmap
 *       catalog already ships their bytes, so the archive does not duplicate
 *       ~14 MB of PNGs.</li>
 * </ul>
 *
 * <p>The SDK and aapt2 stay dev-time inputs; only the generated files ship.
 */
public final class FrameworkResources {

    private static final String INDEX_NAME = "index.txt";
    private static final String ARCHIVE_NAME = "framework-res.zip";
    private static final String RESOURCES_ARSC = "resources.arsc";
    private static final int TYPE_REFERENCE = 0x01;
    private static final String FEATURE_FLAGS =
            "android.appwidget.flags.use_smaller_app_widget_system_radius:ro=false";
    private static final Set<String> BITMAP_EXTENSIONS = Set.of(
            ".png", ".webp", ".jpg", ".jpeg", ".gif");

    private FrameworkResources() {
    }

    /**
     * Runs {@code FrameworkResources <outDir> <workDir> [androidJar] [aapt2]}.
     * The two optional paths default to the local API 36 SDK installation. The
     * compiled resource archive is written to a {@code framework-res} sibling
     * of {@code outDir}.
     */
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 2 || args.length > 4) {
            throw new IllegalArgumentException("usage: FrameworkResources "
                    + "<outDir> <workDir> [androidJarPath] [aapt2Path]");
        }
        Path outDir = Paths.get(args[0]);
        Path workDir = Paths.get(args[1]);
        Path jar = args.length >= 3 ? Paths.get(args[2])
                : Sdk.findJar(Sdk.TARGET_API);
        if (jar == null || Sdk.apiLevelOf(jar) != Sdk.TARGET_API) {
            throw new IllegalArgumentException("no local android-36 android.jar "
                    + "(set ANDROID_HOME/ANDROID_SDK_ROOT or pass the path)");
        }
        Path aapt2 = args.length >= 4 ? Paths.get(args[3]) : Sdk.findAapt2();
        if (aapt2 == null || !Files.isRegularFile(aapt2)) {
            throw new IllegalArgumentException("no Android SDK build-tools 36.0.0 "
                    + "aapt2 (or pass its path)");
        }
        ImportStats stats = generate(jar, aapt2, outDir, workDir);
        System.out.println("AOSP framework resources: " + stats.resourceCount()
                + " resources, " + stats.assetCount() + " bitmap assets -> " + outDir);
        System.out.println("AOSP framework archive: " + stats.archiveEntries()
                + " entries, " + stats.archiveBytes() + " bytes -> "
                + archivePath(outDir));
    }

    private static ImportStats generate(Path jar, Path aapt2, Path outDir,
            Path workDir) throws IOException, InterruptedException {
        Path platform = jar.getParent();
        if (platform == null) {
            throw new IllegalArgumentException("android.jar has no platform directory");
        }
        Path resourceDir = platform.resolve("data").resolve("res");
        if (!Files.isDirectory(resourceDir)) {
            throw new IOException("SDK resource directory is missing: " + resourceDir);
        }
        Files.createDirectories(workDir);
        Path manifest = workDir.resolve("AndroidManifest.xml");
        Files.writeString(manifest, "<manifest xmlns:android="
                + "\"http://schemas.android.com/apk/res/android\" "
                + "package=\"android\" />\n", StandardCharsets.UTF_8);
        Path compiled = workDir.resolve("compiled.zip");
        run(List.of(aapt2.toString(), "compile", "--feature-flags", FEATURE_FLAGS,
                "--dir", resourceDir.toString(), "-o", compiled.toString()));
        Path linked = workDir.resolve("framework-res.apk");
        run(List.of(aapt2.toString(), "link", "-o", linked.toString(),
                "-I", jar.toString(), "--manifest", manifest.toString(),
                "--min-sdk-version", Integer.toString(Sdk.TARGET_API),
                "--target-sdk-version", Integer.toString(Sdk.TARGET_API),
                "--java", workDir.resolve("java").toString(),
                "--private-symbols", "com.android.internal",
                "--no-resource-removal", "-x", compiled.toString()));
        ResourceTable table = readResourceTable(linked);
        ImportStats bitmaps = importBitmaps(resourceDir, outDir, table::idFor, table);
        ArchiveStats archive = importArchive(linked, archivePath(outDir));
        return new ImportStats(bitmaps.resourceCount(), bitmaps.assetCount(),
                archive.entries(), archive.bytes());
    }

    /** The committed compiled-resource archive beside the bitmap baseline. */
    static Path archivePath(Path bitmapDir) {
        Path root = bitmapDir.getParent();
        Path parent = root == null ? bitmapDir : root;
        return parent.resolve("framework-res").resolve(ARCHIVE_NAME);
    }

    private static void run(List<String> command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command).inheritIO().start();
        try {
            int status = process.waitFor();
            if (status != 0) {
                throw new IOException("aapt2 exited with status " + status);
            }
        } catch (InterruptedException interrupted) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw interrupted;
        }
    }

    private static ResourceTable readResourceTable(Path apk) throws IOException {
        try (ZipFile zip = new ZipFile(apk.toFile())) {
            ZipEntry entry = zip.getEntry(RESOURCES_ARSC);
            if (entry == null) {
                throw new IOException("linked framework has no resources.arsc");
            }
            try (InputStream stream = zip.getInputStream(entry)) {
                return ResourceTable.parse(stream.readAllBytes());
            }
        }
    }

    /**
     * Copies the linked {@code resources.arsc} and every non-bitmap resource
     * entry into a deterministic archive (sorted, fixed timestamps).
     */
    static ArchiveStats importArchive(Path linkedApk, Path archivePath)
            throws IOException {
        Path directory = archivePath.getParent();
        if (directory != null) {
            Files.createDirectories(directory);
        }
        Path temp = archivePath.resolveSibling(ARCHIVE_NAME + ".tmp");
        List<String> names = new ArrayList<>();
        try (ZipFile zip = new ZipFile(linkedApk.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || isBitmap(name)) {
                    continue;
                }
                if (RESOURCES_ARSC.equals(name) || name.startsWith("res/")) {
                    names.add(name);
                }
            }
            Collections.sort(names);
            long bytes = 0;
            try (ZipOutputStream out = new ZipOutputStream(
                    Files.newOutputStream(temp))) {
                for (String name : names) {
                    ZipEntry entry = new ZipEntry(name);
                    entry.setTime(0L);
                    out.putNextEntry(entry);
                    try (InputStream in = zip.getInputStream(zip.getEntry(name))) {
                        bytes += in.transferTo((OutputStream) out);
                    }
                    out.closeEntry();
                }
            }
            Files.move(temp, archivePath, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            return new ArchiveStats(names.size(), bytes);
        }
    }

    private static boolean isBitmap(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String extension : BITMAP_EXTENSIONS) {
            if (lower.endsWith(extension)) {
                return true;
            }
        }
        return false;
    }

    @FunctionalInterface
    interface IdLookup {
        long find(String type, String name);
    }

    record ImportStats(int resourceCount, int assetCount, int archiveEntries,
            long archiveBytes) {
    }

    record ArchiveStats(int entries, long bytes) {
    }

    /** Copies original bitmap files and writes the deterministic runtime index. */
    static ImportStats importBitmaps(Path resourceDir, Path outDir, IdLookup ids)
            throws IOException {
        return importBitmaps(resourceDir, outDir, ids, null);
    }

    private static ImportStats importBitmaps(Path resourceDir, Path outDir,
            IdLookup ids, ResourceTable table) throws IOException {
        List<Asset> assets = new ArrayList<>();
        Map<String, Integer> resourceIds = new HashMap<>();
        try (Stream<Path> files = Files.walk(resourceDir)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Path relative = resourceDir.relativize(file);
                if (relative.getNameCount() != 2) {
                    continue;
                }
                String directory = relative.getName(0).toString();
                String type = resourceType(directory);
                String filename = Objects.requireNonNull(relative.getFileName()).toString();
                String extension = extension(filename);
                if (type == null || !BITMAP_EXTENSIONS.contains(extension)) {
                    continue;
                }
                String name = resourceName(filename, extension);
                long packed = ids.find(type, name);
                if (packed <= 0 || packed > 0xFFFFFFFFL || (packed >>> 24) != 0x01) {
                    throw new IOException("aapt2 did not assign an android id to "
                            + type + "/" + name);
                }
                int id = (int) packed;
                String key = type + "/" + name;
                Integer previous = resourceIds.putIfAbsent(key, id);
                if (previous != null && previous != id) {
                    throw new IOException("conflicting ids for " + key);
                }
                String qualifiers = directory.length() == type.length() ? "-"
                        : directory.substring(type.length() + 1);
                String path = relative.toString().replace(
                        FileSystems.getDefault().getSeparator().charAt(0), '/');
                assets.add(new Asset(id, type, name, density(qualifiers), qualifiers,
                        path, file));
            }
        }
        assets.sort(Comparator.comparingInt(Asset::id)
                .thenComparing(Asset::path));
        Files.createDirectories(outDir);
        Set<String> paths = new HashSet<>();
        for (Asset asset : assets) {
            paths.add(asset.path());
            Path destination = outDir.resolve(asset.path());
            Files.createDirectories(Objects.requireNonNull(destination.getParent()));
            Files.copy(asset.source(), destination, StandardCopyOption.REPLACE_EXISTING);
        }
        List<String> lines = new ArrayList<>();
        lines.add("# Tartine generated AOSP API 36 framework bitmap index v1");
        lines.add("# id type name source-density qualifiers path");
        for (Asset asset : assets) {
            lines.add(String.format(Locale.ROOT, "%08x %s %s %d %s %s",
                    asset.id(), asset.type(), asset.name(), asset.density(),
                    asset.qualifiers(), asset.path()));
        }
        List<Alias> aliases = table == null ? List.of()
                : bitmapAliases(table, resourceIds);
        for (Alias alias : aliases) {
            lines.add(String.format(Locale.ROOT, "alias %08x %s %s %08x",
                    alias.id(), alias.type(), alias.name(), alias.targetId()));
        }
        Set<String> oldPaths = indexedPaths(outDir.resolve(INDEX_NAME));
        Files.writeString(outDir.resolve(INDEX_NAME),
                String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
        for (String oldPath : oldPaths) {
            if (!paths.contains(oldPath)) {
                Files.deleteIfExists(outDir.resolve(oldPath));
            }
        }
        return new ImportStats(resourceIds.size() + aliases.size(), assets.size(),
                0, 0L);
    }

    /** Exact references to indexed bitmaps; XML bitmap wrappers stay behavioral. */
    private static List<Alias> bitmapAliases(ResourceTable table,
            Map<String, Integer> resources) {
        Set<Integer> directIds = new HashSet<>(resources.values());
        List<Alias> aliases = new ArrayList<>();
        for (long packed : table.ids()) {
            int id = (int) packed;
            String type = table.typeName(packed);
            if ((packed >>> 24) != 0x01 || directIds.contains(id)
                    || type == null || resourceType(type) == null) {
                continue;
            }
            int target = 0;
            boolean reference = true;
            for (ResourceTable.ConfValue value : table.byId(packed)) {
                if (value.dataType() != TYPE_REFERENCE || value.data() == 0
                        || (target != 0 && target != value.data())) {
                    reference = false;
                    break;
                }
                target = value.data();
            }
            if (reference && directIds.contains(target)) {
                aliases.add(new Alias(id, type, table.entryName(packed), target));
            }
        }
        aliases.sort(Comparator.comparingInt(Alias::id));
        return aliases;
    }

    private static Set<String> indexedPaths(Path index) throws IOException {
        Set<String> paths = new HashSet<>();
        if (!Files.isRegularFile(index)) {
            return paths;
        }
        for (String line : Files.readAllLines(index, StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.split(" ");
            if (fields.length == 6) {
                paths.add(fields[5]);
            }
        }
        return paths;
    }

    private static String resourceType(String directory) {
        for (String type : List.of("drawable", "mipmap")) {
            if (directory.equals(type) || directory.startsWith(type + "-")) {
                return type;
            }
        }
        return null;
    }

    private static String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot).toLowerCase(Locale.ROOT);
    }

    private static String resourceName(String filename, String extension) {
        String name = filename.substring(0, filename.length() - extension.length());
        return name.endsWith(".9") ? name.substring(0, name.length() - 2) : name;
    }

    static int density(String qualifiers) {
        for (String qualifier : qualifiers.split("-")) {
            switch (qualifier) {
                case "ldpi":
                    return 120;
                case "mdpi":
                    return 160;
                case "tvdpi":
                    return 213;
                case "hdpi":
                    return 240;
                case "xhdpi":
                    return 320;
                case "xxhdpi":
                    return 480;
                case "xxxhdpi":
                    return 640;
                case "nodpi":
                    return 0xFFFF;
                default:
                    if (qualifier.endsWith("dpi")) {
                        String number = qualifier.substring(0, qualifier.length() - 3);
                        if (!number.isEmpty() && number.chars().allMatch(Character::isDigit)) {
                            return Integer.parseInt(number);
                        }
                    }
            }
        }
        return 0;
    }

    private record Asset(int id, String type, String name, int density,
            String qualifiers, String path, Path source) {
    }

    private record Alias(int id, String type, String name, int targetId) {
    }
}
