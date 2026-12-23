package tartine.tx;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.logging.Logger;
import tartine.dex.Dex;
import tartine.dex.DexClass;
import tartine.dex.DexSet;
import tartine.guest.SandboxDenied;

/**
 * Whole-app translation into the installed class archive.
 *
 * <p>The installer walks every unique class in a multidex set once, emits its
 * normal (non-strict) translated bytes, and writes them into a JAR whose entry
 * names are the class-file internal names ({@code android/app/Activity.class}).
 * Classes the sandbox refuses, and classes the translator cannot emit at all,
 * are skipped and counted: the loader's lazy per-class path remains the
 * fallback for exactly those classes, so installation never makes a run less
 * capable than it was before caching.
 *
 * <p>Translation can run on several worker threads. Each worker owns its
 * {@link ReferenceResolver} (whose memo tables are deliberately unsynchronized)
 * and writes to its own result slots; the caller writes the JAR in the original
 * dex order, so the archive contents do not depend on scheduling. Progress is
 * serialized through one reporter.
 *
 * <p>The JAR is written to a temporary file in the target directory and moved
 * into place only after every class has been written. Callers publish the
 * install key after this method returns, so a crash during the sweep leaves
 * the previous key (and previous JAR) untouched.
 */
public final class Installer {
    private static final Logger log =
            Logger.getLogger(Installer.class.getName());

    /** At most about this many updates per installation. */
    private static final int PROGRESS_BUCKETS = 100;

    private Installer() {
    }

    /**
     * One completed sweep: {@code classes} unique dex classes, of which
     * {@code written} made it into the JAR and {@code skipped} did not.
     */
    public record Result(int classes, int written, int skipped, Path jar) {
    }

    /**
     * Translates every unique class in {@code dexes} into {@code jar}.
     * {@code hostLoader} resolves host types for frame computation and
     * reference checking; it is the same loader the runtime guest loader will
     * use as its parent. {@code threadCount} is capped at the available
     * processors and at the class count; one keeps the sequential path.
     */
    public static Result install(String packageName, DexSet dexes, Path jar,
            ClassLoader hostLoader, int threadCount, InstallProgress progress)
            throws IOException {
        Map<String, DexClass> unique = new LinkedHashMap<>();
        for (Dex dex : dexes.dexes()) {
            for (DexClass cls : dex.classes()) {
                unique.putIfAbsent(cls.type, cls);
            }
        }
        List<DexClass> all = new ArrayList<>(unique.values());
        final Map<String, List<DexClass.DexField>> synths =
                TxTranslator.fieldSynths(all);
        Set<String> guestInterfaces = new HashSet<>();
        for (DexClass cls : all) {
            if ((cls.accessFlags & TxTranslator.ACC_INTERFACE) != 0) {
                guestInterfaces.add(cls.type);
            }
        }
        final int workers = Math.min(workerCount(threadCount,
                Runtime.getRuntime().availableProcessors()),
                Math.max(1, all.size()));

        Path target = jar.toAbsolutePath();
        Path parent = target.getParent();
        if (parent == null) {
            throw new IOException("installation JAR has no parent: " + jar);
        }
        Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, "classes-", ".jar.tmp");
        boolean success = false;
        boolean previousStrict = TxTranslator.strictGaps();
        TxTranslator.setStrictGaps(false);
        try {
            if (progress != null) {
                progress.start(packageName, all.size());
            }
            ProgressReporter reporter = new ProgressReporter(progress,
                    all.size());
            long translationStart = System.nanoTime();
            byte[][] translated = translateAll(all, unique, synths,
                    guestInterfaces, hostLoader, workers, reporter);
            log.fine("install: translated " + all.size() + " classes with "
                    + workers + " workers in "
                    + (System.nanoTime() - translationStart) / 1_000_000_000.0
                    + "s");
            int written = 0;
            int skipped = 0;
            try (OutputStream file = Files.newOutputStream(temp);
                    JarOutputStream out = new JarOutputStream(file,
                            manifest(packageName))) {
                for (int index = 0; index < all.size(); index++) {
                    byte[] bytes = translated[index];
                    if (bytes == null) {
                        skipped++;
                    } else {
                        String entry = TxDescriptors.internal(
                                all.get(index).type) + ".class";
                        out.putNextEntry(new JarEntry(entry));
                        out.write(bytes);
                        out.closeEntry();
                        written++;
                    }
                }
                out.putNextEntry(new JarEntry(TranslatedLoader.CLASS_INDEX));
                for (DexClass cls : all) {
                    out.write((cls.type + "\n").getBytes(
                            StandardCharsets.UTF_8));
                }
                out.closeEntry();
            }
            move(temp, target);
            success = true;
            return new Result(all.size(), written, skipped, target);
        } finally {
            TxTranslator.setStrictGaps(previousStrict);
            try {
                Files.deleteIfExists(temp);
            } catch (IOException e) {
                log.fine("installation temp cleanup failed: " + temp + ": " + e);
            }
            if (progress != null) {
                progress.finish(success);
            }
        }
    }

    /** Effective workers for a requested count and host processor count. */
    static int workerCount(int requested, int availableProcessors) {
        return Math.max(1, Math.min(requested,
                Math.max(1, availableProcessors)));
    }

    /** Translates in dex order into result slots, possibly in parallel. */
    private static byte[][] translateAll(List<DexClass> all,
            Map<String, DexClass> unique,
            Map<String, List<DexClass.DexField>> synths,
            Set<String> guestInterfaces, ClassLoader hostLoader, int workers,
            ProgressReporter progress) throws IOException {
        byte[][] translated = new byte[all.size()][];
        if (workers <= 1 || all.size() < 2) {
            ReferenceResolver resolver = new ReferenceResolver(unique::get,
                    synths, guestInterfaces, hostLoader);
            for (int index = 0; index < all.size(); index++) {
                translated[index] = translate(all.get(index), unique, synths,
                        guestInterfaces, resolver, hostLoader);
                progress.advance();
            }
            return translated;
        }

        int chunk = (all.size() + workers - 1) / workers;
        List<Callable<Void>> tasks = new ArrayList<>();
        for (int from = 0; from < all.size(); from += chunk) {
            final int start = from;
            final int end = Math.min(all.size(), from + chunk);
            tasks.add(() -> {
                ReferenceResolver resolver = new ReferenceResolver(unique::get,
                        synths, guestInterfaces, hostLoader);
                for (int index = start; index < end; index++) {
                    translated[index] = translate(all.get(index), unique,
                            synths, guestInterfaces, resolver, hostLoader);
                    progress.advance();
                }
                return null;
            });
        }
        try (ExecutorService pool = Executors.newFixedThreadPool(workers,
                Installer::daemonThread)) {
            List<Future<Void>> futures = pool.invokeAll(tasks);
            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("installation interrupted", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IOException("installation translation failed", cause);
        }
        return translated;
    }

    /** Daemon workers never outlive a failed launcher. */
    private static Thread daemonThread(Runnable task) {
        Thread thread = new Thread(task, "tartine-install");
        thread.setDaemon(true);
        return thread;
    }

    /**
     * One class's installed bytes, or {@code null} when the class is refused
     * by the sandbox or cannot be translated. Method-level gaps are already
     * degraded to named stubs by the normal non-strict translator.
     */
    private static byte[] translate(DexClass cls,
            Map<String, DexClass> unique,
            Map<String, List<DexClass.DexField>> synths,
            Set<String> guestInterfaces, ReferenceResolver resolver,
            ClassLoader hostLoader) {
        String dotted = TxDescriptors.internal(cls.type).replace('/', '.');
        if (SandboxPolicy.isReservedGuestName(dotted)) {
            log.fine("install: skip reserved guest name " + dotted);
            return null;
        }
        String denial = SandboxPolicy.guestMetadataDenial(cls,
                internal -> unique.containsKey("L" + internal + ";"));
        if (denial != null) {
            log.fine("install: skip " + cls.type + ": " + denial);
            return null;
        }
        try {
            return TxTranslator.translate(cls, synths, guestInterfaces,
                    unique::get, hostLoader, resolver);
        } catch (SandboxDenied denied) {
            log.fine("install: skip " + cls.type + ": sandbox denied: "
                    + denied.getMessage());
            return null;
        } catch (LinkageError | RuntimeException failure) {
            log.fine("install: skip " + cls.type + ": " + failure);
            return null;
        }
    }

    /** Throttled, ordered progress shared by sequential and worker paths. */
    private static final class ProgressReporter {
        private final InstallProgress progress;
        private final int total;
        private final int step;
        private int completed;

        ProgressReporter(InstallProgress progress, int total) {
            this.progress = progress;
            this.total = total;
            this.step = Math.max(1, total / PROGRESS_BUCKETS);
        }

        synchronized void advance() {
            completed++;
            if (progress != null
                    && (completed == total || completed % step == 0)) {
                progress.update(completed, total);
            }
        }
    }

    /** A JAR manifest carrying enough identity for manual inspection. */
    private static Manifest manifest(String packageName) {
        Manifest manifest = new Manifest();
        Attributes attributes = manifest.getMainAttributes();
        attributes.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        attributes.putValue("Created-By", "Tartine");
        attributes.putValue("X-Tartine-Package",
                packageName == null ? "" : packageName);
        attributes.putValue("X-Tartine-Translator",
                TranslatorVersion.version());
        return manifest;
    }

    /** Replaces {@code target} atomically when the filesystem supports it. */
    private static void move(Path temp, Path target) throws IOException {
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
