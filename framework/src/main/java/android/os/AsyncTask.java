package android.os;

import android.util.Log;
import java.util.ArrayDeque;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AOSP {@code android.os.AsyncTask}.
 *
 * <p>Ported from aosp-frameworks-base/core/java/android/os/AsyncTask.java:
 * the serial executor, the daemon pool, the PENDING/RUNNING/FINISHED state
 * machine, the one-shot execution rule and the cancel/get contract are the
 * platform's. Result and progress delivery go through the main Looper's
 * Handler; the desktop Handler delivers inline (see Handler's desktop
 * mapping), so callbacks still run on the posting thread until Message
 * delivery is ported.
 */
public abstract class AsyncTask<Params, Progress, Result> {
    private static final String LOG_TAG = "AsyncTask";

    private static final int CPU_COUNT = Runtime.getRuntime()
            .availableProcessors();
    private static final int CORE_POOL_SIZE = Math.max(2,
            Math.min(CPU_COUNT - 1, 4));
    private static final int MAXIMUM_POOL_SIZE = CPU_COUNT * 2 + 1;
    private static final int KEEP_ALIVE_SECONDS = 30;

    private static final BlockingQueue<Runnable> sPoolWorkQueue =
            new LinkedBlockingQueue<>(128);

    private static final ThreadFactory sThreadFactory = new ThreadFactory() {
        private final AtomicInteger count = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable,
                    "AsyncTask #" + count.getAndIncrement());
            // The desktop probe must not be kept alive by idle SDK workers.
            thread.setDaemon(true);
            return thread;
        }
    };

    public static final Executor THREAD_POOL_EXECUTOR;

    static {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(CORE_POOL_SIZE,
                MAXIMUM_POOL_SIZE, KEEP_ALIVE_SECONDS, TimeUnit.SECONDS,
                sPoolWorkQueue, sThreadFactory);
        executor.allowCoreThreadTimeOut(true);
        THREAD_POOL_EXECUTOR = executor;
    }

    public static final Executor SERIAL_EXECUTOR = new SerialExecutor();

    private static volatile Handler sHandler;
    private static volatile Executor sDefaultExecutor = SERIAL_EXECUTOR;

    private final WorkerRunnable<Params, Result> mWorker;
    private final FutureTask<Result> mFuture;

    private volatile Status mStatus = Status.PENDING;
    private final AtomicBoolean mCancelled = new AtomicBoolean();
    private final AtomicBoolean mTaskInvoked = new AtomicBoolean();

    /** AOSP AsyncTask.Status. */
    public enum Status {
        PENDING,
        RUNNING,
        FINISHED,
    }

    private static class SerialExecutor implements Executor {
        final ArrayDeque<Runnable> tasks = new ArrayDeque<>();
        Runnable active;

        @Override
        public synchronized void execute(final Runnable runnable) {
            tasks.offer(() -> {
                try {
                    runnable.run();
                } finally {
                    scheduleNext();
                }
            });
            if (active == null) {
                scheduleNext();
            }
        }

        protected synchronized void scheduleNext() {
            if ((active = tasks.poll()) != null) {
                THREAD_POOL_EXECUTOR.execute(active);
            }
        }
    }

    private static abstract class WorkerRunnable<Params, Result>
            implements Callable<Result> {
        Params[] params;
    }

    public AsyncTask() {
        mWorker = new WorkerRunnable<>() {
            @Override
            public Result call() throws Exception {
                mTaskInvoked.set(true);
                Result result = doInBackground(mWorker.params);
                return postResult(result);
            }
        };
        mFuture = new FutureTask<>(mWorker) {
            @Override
            protected void done() {
                try {
                    postResultIfNotInvoked(get());
                } catch (InterruptedException e) {
                    Log.w(LOG_TAG, e);
                } catch (ExecutionException e) {
                    throw new RuntimeException(
                            "An error occurred while executing doInBackground()",
                            e.getCause());
                } catch (CancellationException e) {
                    postResultIfNotInvoked(null);
                }
            }
        };
    }

    private static Handler getHandler() {
        if (sHandler == null) {
            synchronized (AsyncTask.class) {
                if (sHandler == null && Looper.getMainLooper() != null) {
                    sHandler = new Handler(Looper.getMainLooper());
                }
            }
        }
        return sHandler;
    }

    /** AOSP setDefaultExecutor. */
    public static void setDefaultExecutor(Executor executor) {
        sDefaultExecutor = executor;
    }

    public final Status getStatus() {
        return mStatus;
    }

    protected abstract Result doInBackground(Params... params);

    protected void onPreExecute() {
    }

    protected void onPostExecute(Result result) {
    }

    protected void onProgressUpdate(Progress... values) {
    }

    protected void onCancelled(Result result) {
        onCancelled();
    }

    protected void onCancelled() {
    }

    public final boolean isCancelled() {
        return mCancelled.get();
    }

    public final boolean cancel(boolean mayInterruptIfRunning) {
        mCancelled.set(true);
        return mFuture.cancel(mayInterruptIfRunning);
    }

    public final Result get() throws InterruptedException, ExecutionException {
        return mFuture.get();
    }

    public final Result get(long timeout, TimeUnit unit)
            throws InterruptedException, ExecutionException,
            TimeoutException {
        return mFuture.get(timeout, unit);
    }

    @SafeVarargs
    public final AsyncTask<Params, Progress, Result> execute(Params... params) {
        return executeOnExecutor(sDefaultExecutor, params);
    }

    public static void execute(Runnable runnable) {
        sDefaultExecutor.execute(runnable);
    }

    @SafeVarargs
    public final AsyncTask<Params, Progress, Result> executeOnExecutor(
            Executor executor, Params... params) {
        if (mStatus != Status.PENDING) {
            switch (mStatus) {
                case RUNNING:
                    throw new IllegalStateException("Cannot execute task:"
                            + " the task is already running.");
                case FINISHED:
                    throw new IllegalStateException("Cannot execute task:"
                            + " the task has already been executed"
                            + " (a task can be executed only once)");
                default:
                    break;
            }
        }
        mStatus = Status.RUNNING;
        onPreExecute();
        mWorker.params = params;
        executor.execute(mFuture);
        return this;
    }

    @SafeVarargs
    protected final void publishProgress(Progress... values) {
        if (isCancelled()) {
            return;
        }
        Handler handler = getHandler();
        if (handler == null) {
            onProgressUpdate(values);
        } else {
            handler.post(() -> onProgressUpdate(values));
        }
    }

    private Result postResult(Result result) {
        Handler handler = getHandler();
        if (handler == null) {
            finish(result);
        } else {
            handler.post(() -> finish(result));
        }
        return result;
    }

    private void postResultIfNotInvoked(Result result) {
        if (!mTaskInvoked.get()) {
            postResult(result);
        }
    }

    private void finish(Result result) {
        if (isCancelled()) {
            onCancelled(result);
        } else {
            onPostExecute(result);
        }
        mStatus = Status.FINISHED;
    }
}
