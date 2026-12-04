package android.app.job;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * Tartine: base class for a service that the {@link JobScheduler} runs.
 * Ported per-method from
 * aosp-frameworks-base/core/java/android/app/job/JobService.java (AOSP):
 * <ul>
 *   <li>AOSP creates the {@link JobServiceEngine} lazily in the final
 *       {@code onBind}, not {@code onCreate} (the guest typically calls
 *       {@code Service.onCreate} in its own override), so the shell does the
 *       same. The anonymous engine delegates {@code onStartJob}/{@code
 *       onStopJob} back to the guest subclass.</li>
 *   <li>{@code onStartJob}/{@code onStopJob} stay abstract, exactly as
 *       AOSP; a job service must implement them.</li>
 *   <li>{@code jobFinished} relays to the engine the same way.</li>
 * </ul>
 */
public abstract class JobService extends Service {

    /** AOSP JobService.java: PERMISSION_BIND. */
    public static final String PERMISSION_BIND =
            "android.permission.BIND_JOB_SERVICE";

    /** AOSP JobService.java: RESULT_FAILURE. */
    public static final int RESULT_FAILURE = 0;
    /** AOSP JobService.java: RESULT_SUCCESS. */
    public static final int RESULT_SUCCESS = 1;

    /** AOSP JobService.java: START_NOT_STICKY. */
    public static final int START_NOT_STICKY = 0;
    /** AOSP JobService.java: START_STICKY. */
    public static final int START_STICKY = 1;
    /** AOSP JobService.java: START_REDELIVER_INTENT. */
    public static final int START_REDELIVER_INTENT = 2;

    /** AOSP JobService.java: STOP_REASON_UNDEFINED. */
    public static final int STOP_REASON_UNDEFINED = 0;
    /** AOSP JobService.java: STOP_REASON_TIMEOUT. */
    public static final int STOP_REASON_TIMEOUT = 1;
    /** AOSP JobService.java: STOP_REASON_DEVICE_STATE. */
    public static final int STOP_REASON_DEVICE_STATE = 2;
    /** AOSP JobService.java: STOP_REASON_CONSTRAINT_CHARGING. */
    public static final int STOP_REASON_CONSTRAINT_CHARGING = 3;
    /** AOSP JobService.java: STOP_REASON_CONSTRAINT_BATTERY_NOT_LOW. */
    public static final int STOP_REASON_CONSTRAINT_BATTERY_NOT_LOW = 4;
    /** AOSP JobService.java: STOP_REASON_CONSTRAINT_CONNECTIVITY. */
    public static final int STOP_REASON_CONSTRAINT_CONNECTIVITY = 5;
    /** AOSP JobService.java: STOP_REASON_CONSTRAINT_DEVICE_IDLE. */
    public static final int STOP_REASON_CONSTRAINT_DEVICE_IDLE = 6;
    /** AOSP JobService.java: STOP_REASON_CONSTRAINT_STORAGE_NOT_LOW. */
    public static final int STOP_REASON_CONSTRAINT_STORAGE_NOT_LOW = 7;
    /** AOSP JobService.java: STOP_REASON_QUOTA. */
    public static final int STOP_REASON_QUOTA = 8;
    /** AOSP JobService.java: STOP_REASON_BACKGROUND_RESTRICTION. */
    public static final int STOP_REASON_BACKGROUND_RESTRICTION = 9;
    /** AOSP JobService.java: STOP_REASON_USER. */
    public static final int STOP_REASON_USER = 10;
    /** AOSP JobService.java: STOP_REASON_APP_STANDBY. */
    public static final int STOP_REASON_APP_STANDBY = 11;
    /** AOSP JobService.java: STOP_REASON_SYSTEM_PROCESSING. */
    public static final int STOP_REASON_SYSTEM_PROCESSING = 12;
    /** AOSP JobService.java: STOP_REASON_PREEMPT. */
    public static final int STOP_REASON_PREEMPT = 13;
    /** AOSP JobService.java: STOP_REASON_TIMEOUT_ABANDONED. */
    public static final int STOP_REASON_TIMEOUT_ABANDONED = 14;
    /** AOSP JobService.java: STOP_REASON_DEVICE_THERMAL. */
    public static final int STOP_REASON_DEVICE_THERMAL = 15;

    private JobServiceEngine mEngine;

    /**
     * AOSP JobService.onBind: lazily create the engine and answer its binder.
     * Final, exactly as AOSP — a job service never overrides the binding.
     */
    @Override
    public final IBinder onBind(Intent arg0) {
        if (mEngine == null) {
            mEngine = new JobServiceEngine(this) {
                @Override
                public boolean onStartJob(JobParameters params) {
                    return JobService.this.onStartJob(params);
                }

                @Override
                public boolean onStopJob(JobParameters params) {
                    return JobService.this.onStopJob(params);
                }
            };
        }
        return mEngine.getBinder();
    }

    /** AOSP JobService.onStartJob: subclass hook, abstract. */
    public abstract boolean onStartJob(JobParameters arg0);

    /** AOSP JobService.onStopJob: subclass hook, abstract. */
    public abstract boolean onStopJob(JobParameters arg0);

    /**
     * AOSP JobService.jobFinished: tell the system the job's work is done.
     * The shell relays to the engine, which has no system callback.
     */
    public final void jobFinished(JobParameters arg0, boolean arg1) {
        mEngine.jobFinished(arg0, arg1);
    }
}
