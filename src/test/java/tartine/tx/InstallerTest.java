package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import tartine.dex.Dex;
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
                getClass().getClassLoader(), InstallProgress.NONE);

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
    void progressStartsUpdatesAndFinishesOnce() throws Exception {
        DexSet dex = fixture();
        Path jar = temp.resolve("progress.jar");
        RecordingProgress progress = new RecordingProgress();
        Installer.Result result = Installer.install("test.app", dex, jar,
                getClass().getClassLoader(), progress);

        assertEquals(result.classes(), progress.total);
        assertTrue(progress.started);
        assertTrue(progress.finished);
        assertTrue(progress.success);
        assertFalse(progress.updates.isEmpty());
        assertEquals(result.classes(),
                progress.updates.get(progress.updates.size() - 1).intValue());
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
