package android.os;

import android.util.Printer;

/**
 * Desktop mapping (Tartine). Ported from
 * aosp-frameworks-base/core/java/android/os/Handler.java:
 * <ul>
 *   <li>Constructors, {@code createAsync} and {@code getLooper} keep the AOSP
 *       shapes: a Handler binds the given {@link Looper} (or the current
 *       thread's looper), records the callback and the async flag, and
 *       reports the same {@code "Can't create handler inside thread ..."}
 *       failure when no Looper was prepared (Handler.java:228-236,
 *       :287-291, :305-312).</li>
 *   <li>Handler's own post chain still runs inline at the post site — the
 *       delivery contract is "runs inline". The desktop Looper pump
 *       ({@code Looper.loop} plus {@code MessageQueue.post}) exists for
 *       host-dispatched window events, not SDK {@code Message} delivery
 *       yet. AOSP's {@code post} -> {@code sendMessageDelayed} ->
 *       {@code enqueueMessage} chain (Handler.java:438-440, :646-648,
 *       :680-690) lands unchanged once {@code Message} delivery is ported;
 *       until then delays cannot be observed and asynchronous ordering has
 *       no effect.</li>
 *   <li>{@code removeCallbacks}/{@code removeMessages}/{@code hasMessages}
 *       therefore find nothing to remove/report.</li>
 * </ul>
 */
public class Handler {

    final Looper mLooper;
    final MessageQueue mQueue;
    final Callback mCallback;
    final boolean mAsynchronous;

    /** Handler.java:218-236. */
    public Handler() {
        this(null, false);
    }

    /** Handler.java:155-158. */
    public Handler(Handler.Callback arg0) {
        this(arg0, false);
    }

    /** Handler.java:165-167. */
    public Handler(Looper arg0) {
        this(arg0, null, false);
    }

    /** Handler.java:176-178. */
    public Handler(Looper arg0, Handler.Callback arg1) {
        this(arg0, arg1, false);
    }

    /** Handler.java:218-236. */
    public Handler(Handler.Callback arg0, boolean arg1) {
        this.mLooper = Looper.myLooper();
        if (mLooper == null) {
            throw new RuntimeException("Can't create handler inside thread "
                    + Thread.currentThread() + " that has not called Looper.prepare()");
        }
        mQueue = mLooper.getQueue();
        mCallback = arg0;
        mAsynchronous = arg1;
    }

    /** Handler.java:260-264 / Desktop mapping for the hidden 3-arg ctor. */
    private Handler(Looper arg0, Handler.Callback arg1,
            boolean arg2) {
        mLooper = arg0;
        mQueue = arg0.getQueue();
        mCallback = arg1;
        mAsynchronous = arg2;
    }

    /** Handler.java:287-291. */
    public static Handler createAsync(Looper arg0) {
        if (arg0 == null) {
            throw new NullPointerException("looper must not be null");
        }
        return new Handler(arg0, null, true);
    }

    /** Handler.java:305-312. */
    public static Handler createAsync(Looper arg0,
            Handler.Callback arg1) {
        if (arg0 == null) {
            throw new NullPointerException("looper must not be null");
        }
        if (arg1 == null) {
            throw new NullPointerException("callback must not be null");
        }
        return new Handler(arg0, arg1, true);
    }

    /** AOSP Handler.dispatchMessage: callback, then Callback, then subclass. */
    public void dispatchMessage(Message arg0) {
        if (arg0.callback != null) {
            arg0.callback.run();
            return;
        }
        if (mCallback != null && mCallback.handleMessage(arg0)) {
            return;
        }
        handleMessage(arg0);
    }

    public final void dump(Printer arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Handler;->dump(Landroid/util/Printer;Ljava/lang/String;)V");
    }

    /** Handler.java:349-351. */
    public final Looper getLooper() {
        return mLooper;
    }

    public String getMessageName(Message arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/os/Handler;->getMessageName(Landroid/os/Message;)Ljava/lang/String;");
    }

    /** AOSP Handler.handleMessage: the base implementation is a no-op. */
    public void handleMessage(Message arg0) {
        // Subclasses override; the platform base does nothing.
    }

    public final boolean hasCallbacks(Runnable arg0) {
        // Inline delivery: nothing stays queued (see class javadoc).
        return false;
    }

    public final boolean hasMessages(int arg0) {
        // Inline delivery: nothing stays queued (see class javadoc).
        return false;
    }

    public final boolean hasMessages(int arg0, Object arg1) {
        // Inline delivery: nothing stays queued (see class javadoc).
        return false;
    }

    public final Message obtainMessage() {
        return Message.obtain(this);
    }

    public final Message obtainMessage(int arg0) {
        return Message.obtain(this, arg0);
    }

    public final Message obtainMessage(int arg0, int arg1, int arg2) {
        return Message.obtain(this, arg0, arg1, arg2);
    }

    public final Message obtainMessage(int arg0, int arg1, int arg2, Object arg3) {
        return Message.obtain(this, arg0, arg1, arg2, arg3);
    }

    public final Message obtainMessage(int arg0, Object arg1) {
        return Message.obtain(this, arg0, arg1);
    }

    /** Handler.java:438-440; desktop inline mapping (see class javadoc). */
    public final boolean post(Runnable arg0) {
        postDelayed(arg0, 0);
        return true;
    }

    /** Handler.java:467-469; desktop inline mapping (see class javadoc). */
    public final boolean postAtFrontOfQueue(Runnable arg0) {
        postDelayed(arg0, 0);
        return true;
    }

    /** Handler.java:563-566; desktop inline mapping (see class javadoc). */
    public final boolean postAtTime(Runnable arg0, Object arg1, long arg2) {
        postDelayed(arg0, 0);
        return true;
    }

    /** Handler.java:590-592; desktop inline mapping (see class javadoc). */
    public final boolean postAtTime(Runnable arg0, long arg1) {
        postDelayed(arg0, 0);
        return true;
    }

    /** Handler.java:540-543; desktop inline mapping (see class javadoc). */
    public final boolean postDelayed(Runnable arg0, Object arg1, long arg2) {
        postDelayed(arg0, 0);
        return true;
    }

    /** Handler.java:510-512; inline on the main looper, queued on others. */
    public final boolean postDelayed(Runnable arg0, long arg1) {
        if (arg0 == null) {
            throw new NullPointerException("runnable must not be null");
        }
        if (shouldQueue()) {
            mQueue.post(arg0);
        } else {
            arg0.run();
        }
        return true;
    }

    /** Handler.java:624-626; inline delivery leaves nothing to remove. */
    public final void removeCallbacks(Runnable arg0) {
        // Nothing stays queued (see class javadoc).
    }

    /** Handler.java:633-635; inline delivery leaves nothing to remove. */
    public final void removeCallbacks(Runnable arg0, Object arg1) {
        // Nothing stays queued (see class javadoc).
    }

    /** Handler.java:647-649; inline delivery leaves nothing to remove. */
    public final void removeCallbacksAndMessages(Object arg0) {
        // Nothing stays queued (see class javadoc).
    }

    /** Handler.java:657-659; inline delivery leaves nothing to remove. */
    public final void removeMessages(int arg0) {
        // Nothing stays queued (see class javadoc).
    }

    /** Handler.java:670-672; inline delivery leaves nothing to remove. */
    public final void removeMessages(int arg0, Object arg1) {
        // Nothing stays queued (see class javadoc).
    }

    public final boolean sendEmptyMessage(int arg0) {
        return sendMessage(obtainMessage(arg0));
    }

    public final boolean sendEmptyMessageAtTime(int arg0, long arg1) {
        return sendMessageAtTime(obtainMessage(arg0), arg1);
    }

    public final boolean sendEmptyMessageDelayed(int arg0, long arg1) {
        return sendMessage(obtainMessage(arg0));
    }

    /**
     * AOSP sendMessage. A HandlerThread's looper is pumped by its own thread
     * (see HandlerThread.run), so a message sent from another thread is
     * queued there and dispatched on the handler thread — GMS's
     * GoogleApiManager asserts exactly that confinement. The main looper is
     * not pumped by the desktop driver yet, so its delivery stays inline.
     */
    public final boolean sendMessage(Message arg0) {
        if (shouldQueue()) {
            mQueue.post(() -> dispatchMessage(arg0));
        } else {
            dispatchMessage(arg0);
        }
        return true;
    }

    /**
     * Whether this handler's looper dispatches on a different thread. Only a
     * looper that is actually pumped (a HandlerThread, a thread inside
     * Looper.loop, or the main looper driven by the render loop) can accept
     * queued work; every other looper keeps the desktop's inline delivery so
     * a prepared-but-unpumped queue cannot silently drop the action.
     */
    private boolean shouldQueue() {
        if (mLooper == null) {
            return false;
        }
        Thread owner = mLooper.getThread();
        return owner != Thread.currentThread()
                && (owner instanceof HandlerThread || mLooper.isPumping());
    }

    public final boolean sendMessageAtFrontOfQueue(Message arg0) {
        return sendMessage(arg0);
    }

    public boolean sendMessageAtTime(Message arg0, long arg1) {
        arg0.when = arg1;
        return sendMessage(arg0);
    }

    public final boolean sendMessageDelayed(Message arg0, long arg1) {
        return sendMessage(arg0);
    }

    public String toString() {
        return "Handler (" + getClass().getName() + ") {"
                + (mCallback != null ? " callback=" + mCallback : "")
                + " async=" + mAsynchronous + "}";
    }

    public static interface Callback {

        public abstract boolean handleMessage(Message arg0);
    }
}
