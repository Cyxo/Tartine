package android.app.job;

import android.app.Service;
import android.os.Binder;
import android.os.IBinder;

/**
 * Tartine: helper for a {@link Service} that talks to the {@link JobScheduler}.
 * Ported per-method from
 * aosp-frameworks-base/core/java/android/app/job/JobServiceEngine.java (AOSP).
 *
 * <p>The device engine owns a real {@code IJobService} stub and posts job
 * callbacks to the service's main-thread {@code Handler}. The shell has no
 * job dispatcher, so no callback is ever posted; the engine keeps the service
 * reference and answers a live local {@link Binder} from {@link #getBinder()}
 * so {@code onBind} has a valid result. {@code androidx}'s
 * {@code JobIntentService} extends this class, which is why it stays
 * non-final and keeps abstract {@code onStartJob}/{@code onStopJob}.
 */
public abstract class JobServiceEngine {

    private final Service mService;
    private final IBinder mBinder = new Binder();

    /** AOSP JobServiceEngine(Service). */
    public JobServiceEngine(Service arg0) {
        mService = arg0;
    }

    /** AOSP JobServiceEngine.getBinder: the binder a Service.onBind returns. */
    public final IBinder getBinder() {
        return mBinder;
    }

    /** The service that owns this engine. */
    protected final Service getService() {
        return mService;
    }

    /** AOSP JobServiceEngine.onStartJob: abstract, implemented by the owner. */
    public abstract boolean onStartJob(JobParameters arg0);

    /** AOSP JobServiceEngine.onStopJob: abstract, implemented by the owner. */
    public abstract boolean onStopJob(JobParameters arg0);

    /**
     * AOSP JobServiceEngine.jobFinished: report completion to the system. The
     * shell has no system callback, so only the null contract is kept.
     */
    public void jobFinished(JobParameters arg0, boolean arg1) {
        if (arg0 == null) {
            throw new NullPointerException("params");
        }
    }

    /** AOSP JobServiceEngine.onNetworkChanged: no dispatcher, nothing to do. */
    public void onNetworkChanged(JobParameters arg0) {
    }
}
