package android.os;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/** Queue and loop pins for the desktop Looper event channel. */
class LooperTest {

    @Test
    void hostPostedActionRunsOnTheLooperThreadAndQuitEndsTheLoop()
            throws Exception {
        AtomicReference<String> actionThread = new AtomicReference<>();
        CountDownLatch ran = new CountDownLatch(1);
        CountDownLatch loopEnded = new CountDownLatch(1);
        Thread looper = new Thread(() -> {
            try {
                Looper.prepare();
                MessageQueue queue = Looper.myQueue();
                // Post from a different thread before the loop starts, the
                // shape the display thread uses for host events.
                Thread poster = new Thread(() -> queue.post(() -> {
                    actionThread.set(Thread.currentThread().getName());
                    ran.countDown();
                    Looper.myLooper().quit();
                }), "event-poster");
                poster.start();
                Looper.loop();
            } finally {
                loopEnded.countDown();
            }
        }, "test-looper");
        looper.start();

        assertTrue(ran.await(2, TimeUnit.SECONDS));
        assertTrue(loopEnded.await(2, TimeUnit.SECONDS));
        assertEquals("test-looper", actionThread.get());
    }

    @Test
    void quitBeforeLoopReturnsImmediately() throws Exception {
        AtomicBoolean ran = new AtomicBoolean();
        Thread looper = new Thread(() -> {
            Looper.prepare();
            Looper.myLooper().quit();
            Looper.myQueue().post(() -> ran.set(true));
            Looper.loop();
        }, "test-looper-quit");
        looper.start();
        looper.join(2_000);
        assertFalse(looper.isAlive());
        assertFalse(ran.get());
    }

    @Test
    void queueDropsPostsAfterQuit() {
        MessageQueue queue = new MessageQueue();
        AtomicBoolean ran = new AtomicBoolean();
        queue.quit();
        queue.post(() -> ran.set(true));
        assertTrue(queue.isIdle());
        assertFalse(ran.get());
    }

    @Test
    void delayedActionStaysQueuedUntilDueAndCanBeRemoved() throws Exception {
        MessageQueue queue = new MessageQueue();
        AtomicBoolean ran = new AtomicBoolean();
        Runnable action = () -> ran.set(true);
        queue.postDelayed(action, 40);

        assertNull(queue.poll());
        assertFalse(queue.isIdle());

        Thread.sleep(60);
        Runnable due = queue.poll();
        assertTrue(due != null);
        due.run();
        assertTrue(ran.get());

        AtomicBoolean cancelled = new AtomicBoolean();
        Runnable pending = () -> cancelled.set(true);
        queue.postDelayed(pending, 40);
        queue.remove(pending);
        Thread.sleep(60);
        assertNull(queue.poll());
        assertFalse(cancelled.get());
    }

    @Test
    void pollDrainsQueuedActionsWithoutBlocking() {
        MessageQueue queue = new MessageQueue();
        AtomicBoolean first = new AtomicBoolean();
        AtomicBoolean second = new AtomicBoolean();
        queue.post(() -> first.set(true));
        queue.post(() -> second.set(true));

        Runnable action;
        while ((action = queue.poll()) != null) {
            action.run();
        }

        assertTrue(first.get());
        assertTrue(second.get());
        assertNull(queue.poll());
        assertTrue(queue.isIdle());

        queue.post(() -> first.set(false));
        queue.quit();
        assertNull(queue.poll());
        assertTrue(first.get());
    }
}
