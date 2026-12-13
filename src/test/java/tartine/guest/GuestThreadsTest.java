package tartine.guest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.dex.Dex;
import tartine.dex.DexSet;
import tartine.dex.FixtureDex;
import tartine.tx.TranslatedLoader;

/** Package-scoped, bounded worker shutdown for the last GUI window. */
class GuestThreadsTest {
    @TempDir
    Path temp;

    private final List<Thread> threads = new ArrayList<>();
    private TranslatedLoader loader;
    private TranslatedLoader otherLoader;

    @BeforeEach
    void createLoaders() throws Exception {
        Path dexFile = temp.resolve("fixture.dex");
        FixtureDex.writeHello(dexFile);
        DexSet dex = DexSet.of(Dex.load(dexFile.toFile()));
        loader = new TranslatedLoader(getClass().getClassLoader(), dex);
        otherLoader = new TranslatedLoader(getClass().getClassLoader(), dex);
    }

    @AfterEach
    void stopThreads() throws Exception {
        for (Thread thread : threads) {
            thread.interrupt();
        }
        for (Thread thread : threads) {
            thread.join(1_000);
        }
        loader.close();
        otherLoader.close();
    }

    @Test
    void shutdownInterruptsAndJoinsOnlyTheClosingPackage() throws Exception {
        CountDownLatch started = new CountDownLatch(3);
        AtomicBoolean rawInterrupted = new AtomicBoolean();
        AtomicBoolean facadeInterrupted = new AtomicBoolean();
        final Thread raw = sleepingWorker("package-raw", loader, started,
                rawInterrupted);
        final Thread facade = sleepingWorker("package-facade",
                new GuestClassLoader(loader), started, facadeInterrupted);
        final Thread other = sleepingWorker("other-package", otherLoader,
                started, new AtomicBoolean());
        assertTrue(started.await(2, TimeUnit.SECONDS));

        int alive = GuestThreads.shutdown(loader);

        assertEquals(0, alive);
        assertFalse(raw.isAlive());
        assertFalse(facade.isAlive());
        assertTrue(rawInterrupted.get());
        assertTrue(facadeInterrupted.get());
        assertTrue(other.isAlive(), "another package must keep running");
    }

    @Test
    void anInterruptIgnoringWorkerConsumesOnlyTheSharedJoinBudget()
            throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        AtomicBoolean running = new AtomicBoolean(true);
        Thread stubborn = new Thread(() -> {
            started.countDown();
            while (running.get()) {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ignored) {
                    // Deliberately uncooperative: exercise the bounded wait.
                }
            }
        }, "interrupt-ignorer");
        stubborn.setContextClassLoader(loader);
        threads.add(stubborn);
        stubborn.start();
        assertTrue(started.await(2, TimeUnit.SECONDS));
        long start = System.nanoTime();

        int alive;
        try {
            alive = GuestThreads.shutdown(loader, List.of(stubborn),
                    Thread.currentThread(), 20);
        } finally {
            running.set(false);
            stubborn.interrupt();
        }
        long elapsed = TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - start);

        assertEquals(1, alive);
        assertTrue(elapsed < 1_000, "shutdown took " + elapsed + "ms");
    }

    private Thread sleepingWorker(String name, ClassLoader context,
            CountDownLatch started, AtomicBoolean interrupted) {
        Thread worker = new Thread(() -> {
            started.countDown();
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException expected) {
                interrupted.set(true);
            }
        }, name);
        worker.setContextClassLoader(context);
        threads.add(worker);
        worker.start();
        return worker;
    }
}
