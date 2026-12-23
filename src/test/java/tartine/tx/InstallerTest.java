package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import tartine.dex.Dex;
import tartine.dex.DexClass;
import tartine.dex.DexSet;
import tartine.dex.FixtureDex;

/** Whole-dex installation and installed-JAR class loading pins. */
final class InstallerTest {
    @TempDir
    Path temp;

    private DexSet fixture() throws Exception {
        Path dexFile = temp.resolve("fixture.dex");
        FixtureDex.writeHello(dexFile);
        return DexSet.of(Dex.load(dexFile.toFile()));
    }

    @Test
    void installsTheWholeFixtureAndLoadsFromTheJar() throws Exception {
        DexSet dex = fixture();
        Path jar = temp.resolve("classes.jar");
        Installer.Result result = Installer.install("test.app", dex, jar,
                getClass().getClassLoader(), 1, InstallProgress.NONE);

        assertTrue(result.written() > 0);
        assertEquals(result.classes(), result.written() + result.skipped());
        assertTrue(Files.size(jar) > 0);

        // A class whose superclass is another guest class must be installed:
        // the sandbox predicate speaks internal names, the dex map speaks
        // descriptors, and getting that wrong skips most of a real APK.
        try (JarFile jarFile = new JarFile(jar.toFile())) {
            assertNotNull(jarFile.getEntry("test/Base.class"));
            assertNotNull(jarFile.getEntry("test/Sub.class"));
        }

        try (TranslatedLoader loader = new TranslatedLoader(
                getClass().getClassLoader(), dex, jar)) {
            Class<?> hello = loader.loadClass("test.Hello");
            Method sum = hello.getDeclaredMethod("sum");
            assertEquals(24, sum.invoke(null));

            Class<?> sub = loader.loadClass("test.Sub");
            Object instance = sub.getDeclaredConstructor().newInstance();
            assertEquals("base", sub.getMethod("who").invoke(instance));
        }
    }

    @Test
    void installedJarCarriesClassIndexAndLoadsWithoutDex() throws Exception {
        DexSet dex = fixture();
        Path jar = temp.resolve("indexed.jar");
        Installer.install("test.app", dex, jar,
                getClass().getClassLoader(), 1, InstallProgress.NONE);

        Set<String> expected = new HashSet<>();
        for (Dex d : dex.dexes()) {
            for (DexClass cls : d.classes()) {
                expected.add(cls.type);
            }
        }
        try (JarFile jarFile = new JarFile(jar.toFile())) {
            JarEntry index = jarFile.getJarEntry(TranslatedLoader.CLASS_INDEX);
            assertNotNull(index);
            Set<String> indexed = new HashSet<>();
            try (InputStream in = jarFile.getInputStream(index)) {
                for (String line : new String(in.readAllBytes(),
                        StandardCharsets.UTF_8).split("\\R")) {
                    if (!line.isBlank()) {
                        indexed.add(line.trim());
                    }
                }
            }
            assertEquals(expected, indexed);
        }

        AtomicBoolean dexLoaded = new AtomicBoolean();
        try (TranslatedLoader loader = TranslatedLoader.fromInstalledJar(
                getClass().getClassLoader(), jar, () -> {
                    dexLoaded.set(true);
                    return dex;
                })) {
            Class<?> hello = loader.loadClass("test.Hello");
            Method sum = hello.getDeclaredMethod("sum");
            assertEquals(24, sum.invoke(null));
            Class<?> sub = loader.loadClass("test.Sub");
            Object instance = sub.getDeclaredConstructor().newInstance();
            assertEquals("base", sub.getMethod("who").invoke(instance));
            assertFalse(dexLoaded.get());
        }
    }

    @Test
    void indexedMissingClassFallsBackToLazyDexTranslation() throws Exception {
        DexSet dex = fixture();
        Path full = temp.resolve("full.jar");
        Installer.install("test.app", dex, full,
                getClass().getClassLoader(), 1, InstallProgress.NONE);
        Path partial = temp.resolve("partial.jar");
        try (JarFile source = new JarFile(full.toFile());
                JarOutputStream out = new JarOutputStream(
                        Files.newOutputStream(partial))) {
            Enumeration<JarEntry> entries = source.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (entry.getName().equals("test/Counter.class")) {
                    continue;
                }
                out.putNextEntry(new JarEntry(entry.getName()));
                try (InputStream in = source.getInputStream(entry)) {
                    in.transferTo(out);
                }
                out.closeEntry();
            }
        }

        AtomicBoolean dexLoaded = new AtomicBoolean();
        try (TranslatedLoader loader = TranslatedLoader.fromInstalledJar(
                getClass().getClassLoader(), partial, () -> {
                    dexLoaded.set(true);
                    return dex;
                })) {
            assertEquals("test.Counter",
                    loader.loadClass("test.Counter").getName());
            assertTrue(dexLoaded.get());
        }
    }

    @Test
    void installedBytesWinAndMissingClassesFallBackToTranslation()
            throws Exception {
        DexSet dex = fixture();
        Path jar = temp.resolve("override.jar");
        writeMarkerJar(jar);

        try (TranslatedLoader loader = new TranslatedLoader(
                getClass().getClassLoader(), dex, jar)) {
            Class<?> hello = loader.loadClass("test.Hello");
            Method marker = hello.getDeclaredMethod("marker");
            assertEquals(123, marker.invoke(null));

            // Not in the installed JAR: the lazy DEX path still answers.
            Class<?> counter = loader.loadClass("test.Counter");
            assertEquals("test.Counter", counter.getName());
        }
    }

    @Test
    void parallelInstallMatchesSequentialClassBytes() throws Exception {
        DexSet dex = fixture();
        Path oneJar = temp.resolve("sequential.jar");
        Path fourJar = temp.resolve("parallel.jar");
        Installer.Result one = Installer.install("test.app", dex, oneJar,
                getClass().getClassLoader(), 1, InstallProgress.NONE);
        Installer.Result four = Installer.install("test.app", dex, fourJar,
                getClass().getClassLoader(), 4, InstallProgress.NONE);

        assertEquals(one.written(), four.written());
        assertEquals(one.skipped(), four.skipped());
        Map<String, byte[]> oneClasses = readClasses(oneJar);
        Map<String, byte[]> fourClasses = readClasses(fourJar);
        assertEquals(oneClasses.keySet(), fourClasses.keySet());
        for (Map.Entry<String, byte[]> entry : oneClasses.entrySet()) {
            assertArrayEquals(entry.getValue(),
                    fourClasses.get(entry.getKey()), entry.getKey());
        }
    }

    @Test
    void workerCountCapsAtProcessorsAndStaysPositive() {
        assertEquals(4, Installer.workerCount(4, 8));
        assertEquals(2, Installer.workerCount(4, 2));
        assertEquals(3, Installer.workerCount(99, 3));
        assertEquals(1, Installer.workerCount(1, 8));
        assertEquals(1, Installer.workerCount(0, 8));
        assertEquals(1, Installer.workerCount(-2, 8));
    }

    @Test
    void progressStartsUpdatesAndFinishesOnce() throws Exception {
        DexSet dex = fixture();
        Path jar = temp.resolve("progress.jar");
        RecordingProgress progress = new RecordingProgress();
        Installer.Result result = Installer.install("test.app", dex, jar,
                getClass().getClassLoader(), 4, progress);

        assertEquals(result.classes(), progress.total);
        assertTrue(progress.started);
        assertTrue(progress.finished);
        assertTrue(progress.success);
        assertFalse(progress.updates.isEmpty());
        for (int index = 1; index < progress.updates.size(); index++) {
            assertTrue(progress.updates.get(index)
                    >= progress.updates.get(index - 1));
        }
        assertEquals(result.classes(),
                progress.updates.get(progress.updates.size() - 1).intValue());
    }

    /** Class entry bytes, keyed by entry name, for archive comparison. */
    private static Map<String, byte[]> readClasses(Path jar) throws Exception {
        Map<String, byte[]> classes = new HashMap<>();
        try (JarFile jarFile = new JarFile(jar.toFile())) {
            Enumeration<JarEntry> entries = jarFile.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) {
                    continue;
                }
                try (InputStream in = jarFile.getInputStream(entry)) {
                    classes.put(entry.getName(), in.readAllBytes());
                }
            }
        }
        return classes;
    }

    /** A hand-built class named test/Hello, distinct from the dex fixture. */
    private static void writeMarkerJar(Path jar) throws Exception {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "test/Hello", null,
                "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(
                Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "marker", "()I",
                null, null);
        method.visitCode();
        method.visitIntInsn(Opcodes.BIPUSH, 123);
        method.visitInsn(Opcodes.IRETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        writer.visitEnd();

        try (JarOutputStream out = new JarOutputStream(
                Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry("test/Hello.class"));
            out.write(writer.toByteArray());
            out.closeEntry();
        }
    }

    private static final class RecordingProgress implements InstallProgress {
        private boolean started;
        private int total;
        private final List<Integer> updates = new ArrayList<>();
        private boolean finished;
        private boolean success;

        @Override
        public void start(String packageName, int classTotal) {
            started = true;
            total = classTotal;
        }

        @Override
        public void update(int completed, int classTotal) {
            updates.add(completed);
        }

        @Override
        public void finish(boolean succeeded) {
            finished = true;
            success = succeeded;
        }
    }
}
