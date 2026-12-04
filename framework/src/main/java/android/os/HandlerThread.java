package android.os;

/**
 * Desktop mapping (Tartine). Ported per-method from
 * aosp-frameworks-base/core/java/android/os/HandlerThread.java: a Thread whose
 * {@link #run()} prepares a {@link Looper}, publishes it to {@link #getLooper()}
 * and then pumps the queue until {@link #quit()}. The desktop looper queue is
 * action-based (see {@link MessageQueue}), so the thread parks in
 * {@link Looper#loop()} exactly like the device implementation and exits when
 * the queue is quit.
 *
 * <p>{@code Process.setThreadPriority} maps onto the JVM thread priority, so
 * the requested Android priority survives as a coarse Java priority.
 */
public class HandlerThread extends Thread {

    /** AOSP line 52: the requested Android thread priority. */
    int mPriority;

    /** AOSP line 53: the Linux tid while running, -1 otherwise. */
    int mTid = -1;

    /** AOSP line 54: the looper prepared on this thread. */
    Looper mLooper;

    /** AOSP line 55: cached handler bound to the looper. */
    private Handler mHandler;

    /** AOSP line 57ff: default-priority thread with the given name. */
    public HandlerThread(String name) {
        super(name);
        mPriority = Process.THREAD_PRIORITY_DEFAULT;
    }

    /** AOSP line 65ff: thread with an explicit Android priority. */
    public HandlerThread(String name, int priority) {
        super(name);
        mPriority = priority;
    }

    /** AOSP line 78: hook run after the looper exists, before it pumps. */
    protected void onLooperPrepared() {
    }

    /** AOSP line 84ff: prepare the looper, then pump until quit. */
    @Override
    public void run() {
        mTid = Process.myTid();
        Looper.prepare();
        synchronized (this) {
            mLooper = Looper.myLooper();
            notifyAll();
        }
        Process.setThreadPriority(mPriority);
        onLooperPrepared();
        Looper.loop();
        mTid = -1;
    }

    /**
     * AOSP line 115ff: the thread's looper, waiting for {@link #run()} to
     * prepare it; null once the thread is no longer alive.
     */
    public Looper getLooper() {
        if (!isAlive()) {
            return null;
        }
        synchronized (this) {
            while (isAlive() && mLooper == null) {
                try {
                    wait();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        return mLooper;
    }

    /** AOSP line 143ff: a Handler bound to this thread's looper. */
    public Handler getThreadHandler() {
        if (mHandler == null) {
            mHandler = new Handler(getLooper());
        }
        return mHandler;
    }

    /** AOSP line 161ff: quit the looper; false when it never started. */
    public boolean quit() {
        Looper looper = getLooper();
        if (looper != null) {
            looper.quit();
            return true;
        }
        return false;
    }

    /** AOSP line 183ff: the desktop queue has no delayed messages. */
    public boolean quitSafely() {
        Looper looper = getLooper();
        if (looper != null) {
            looper.quitSafely();
            return true;
        }
        return false;
    }

    /** AOSP line 203ff: the tid while running, -1 after the loop returns. */
    public int getThreadId() {
        return mTid;
    }
}
