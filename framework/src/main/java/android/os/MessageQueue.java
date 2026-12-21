package android.os;

import java.io.FileDescriptor;
import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * Desktop mapping (Tartine). The device queue is epoll-backed and delivers
 * {@code Message}s; the desktop keeps a thread-safe action queue the host
 * driver can drain: {@link #post(Runnable)} from any thread, {@link #take()}
 * on the looper thread (or {@link #poll()} from a render loop).
 * {@link Looper#loop()} drains it, and {@link #quit()}
 * discards pending work and wakes the pump. Delayed actions stay queued until
 * their due time, which is what {@code Handler.postDelayed} (long-press,
 * debounce and timeout callbacks) relies on.
 *
 * <p>The idle-handler and file-descriptor-listener APIs stay named gaps:
 * the desktop has no idle/epoll middleware yet.
 */
public class MessageQueue {

    private static final class QueuedAction {
        final Runnable runnable;
        final long dueNanos;
        final long sequence;

        QueuedAction(Runnable runnable, long dueNanos, long sequence) {
            this.runnable = runnable;
            this.dueNanos = dueNanos;
            this.sequence = sequence;
        }
    }

    private static final Comparator<QueuedAction> ORDER =
            Comparator.comparingLong((QueuedAction action) -> action.dueNanos)
                    .thenComparingLong(action -> action.sequence);

    private final PriorityQueue<QueuedAction> mActions =
            new PriorityQueue<>(ORDER);
    private long mNextSequence;
    private boolean mQuitting;

    /**
     * Host-driver seam (no SDK counterpart): posts an action to this queue
     * from any thread. Posts after {@link #quit()} are dropped, like AOSP.
     */
    public void post(Runnable action) {
        postDelayed(action, 0);
    }

    /**
     * Posts an action that becomes runnable after {@code delayMillis}.
     * Non-positive delays are due immediately.
     */
    public void postDelayed(Runnable action, long delayMillis) {
        if (action == null) {
            throw new NullPointerException("action");
        }
        long due = System.nanoTime()
                + Math.max(0L, delayMillis) * 1_000_000L;
        synchronized (this) {
            if (mQuitting) {
                return;
            }
            mActions.add(new QueuedAction(action, due, mNextSequence++));
            notifyAll();
        }
    }

    /**
     * Host-driver seam (no SDK counterpart): non-blocking {@link #take()},
     * for a render loop that drains host events between frames. Returns null
     * when the next action is still waiting for its due time.
     */
    public Runnable poll() {
        synchronized (this) {
            if (mQuitting || mActions.isEmpty()) {
                return null;
            }
            QueuedAction next = mActions.peek();
            if (next.dueNanos > System.nanoTime()) {
                return null;
            }
            mActions.poll();
            return next.runnable;
        }
    }

    /**
     * {@code MessageQueue.next()} stand-in: blocks until an action is due or
     * the queue quits. A {@code null} result asks the looper to return.
     */
    Runnable take() {
        synchronized (this) {
            while (!mQuitting) {
                if (mActions.isEmpty()) {
                    if (!waitForAction(0L)) {
                        return null;
                    }
                    continue;
                }
                long remaining = mActions.peek().dueNanos
                        - System.nanoTime();
                if (remaining <= 0) {
                    return mActions.poll().runnable;
                }
                if (!waitForAction(remaining)) {
                    return null;
                }
            }
            return null;
        }
    }

    private boolean waitForAction(long nanos) {
        try {
            if (nanos <= 0) {
                wait();
            } else {
                long millis = nanos / 1_000_000L;
                int extraNanos = (int) (nanos % 1_000_000L);
                wait(millis, extraNanos);
            }
            return true;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** Removes every queued occurrence of {@code action}. */
    public void remove(Runnable action) {
        if (action == null) {
            return;
        }
        synchronized (this) {
            mActions.removeIf(queued -> queued.runnable == action);
        }
    }

    /** AOSP {@code quit()}: discard pending work and unblock the pump. */
    public void quit() {
        synchronized (this) {
            mQuitting = true;
            mActions.clear();
            notifyAll();
        }
    }

    public void addIdleHandler(MessageQueue.IdleHandler arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/MessageQueue;->addIdleHandler(Landroid/os/MessageQueue$IdleHandler;)V");
    }

    public void addOnFileDescriptorEventListener(FileDescriptor arg0, int arg1, MessageQueue.OnFileDescriptorEventListener arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/MessageQueue;->addOnFileDescriptorEventListener(Ljava/io/FileDescriptor;ILandroid/os/MessageQueue$OnFileDescriptorEventListener;)V");
    }

    protected void finalize() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/MessageQueue;->finalize()V");
    }

    public boolean isIdle() {
        synchronized (this) {
            return mActions.isEmpty();
        }
    }

    public void removeIdleHandler(MessageQueue.IdleHandler arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/MessageQueue;->removeIdleHandler(Landroid/os/MessageQueue$IdleHandler;)V");
    }

    public void removeOnFileDescriptorEventListener(FileDescriptor arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/MessageQueue;->removeOnFileDescriptorEventListener(Ljava/io/FileDescriptor;)V");
    }
        public static interface IdleHandler {

        public abstract boolean queueIdle();
        }
        public static interface OnFileDescriptorEventListener {
        public static final int EVENT_ERROR = 4;
        public static final int EVENT_INPUT = 1;
        public static final int EVENT_OUTPUT = 2;

        public abstract int onFileDescriptorEvents(FileDescriptor arg0, int arg1);
        }
    }
