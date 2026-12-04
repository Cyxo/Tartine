package android.app.job;

import android.net.Network;
import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PersistableBundle;
import java.util.ArrayDeque;

/**
 * Tartine: parameters for a running job. Ported per-field from
 * aosp-frameworks-base/core/java/android/app/job/JobParameters.java (AOSP).
 * The shell has no job dispatcher, so a guest never receives one of these at
 * runtime; the type exists so {@link JobService} and
 * {@link JobServiceEngine} signatures resolve and so a future dispatcher can
 * build one.
 */
public final class JobParameters implements Parcelable {

    /** AOSP JobParameters.java: STOP_REASON_UNDEFINED. */
    public static final int STOP_REASON_UNDEFINED = 0;
    /** AOSP JobParameters.java: STOP_REASON_TIMEOUT. */
    public static final int STOP_REASON_TIMEOUT = 1;
    /** AOSP JobParameters.java: STOP_REASON_DEVICE_STATE. */
    public static final int STOP_REASON_DEVICE_STATE = 2;
    /** AOSP JobParameters.java: STOP_REASON_CONSTRAINT_CHARGING. */
    public static final int STOP_REASON_CONSTRAINT_CHARGING = 3;
    /** AOSP JobParameters.java: STOP_REASON_CONSTRAINT_BATTERY_NOT_LOW. */
    public static final int STOP_REASON_CONSTRAINT_BATTERY_NOT_LOW = 4;
    /** AOSP JobParameters.java: STOP_REASON_CONSTRAINT_CONNECTIVITY. */
    public static final int STOP_REASON_CONSTRAINT_CONNECTIVITY = 5;
    /** AOSP JobParameters.java: STOP_REASON_CONSTRAINT_DEVICE_IDLE. */
    public static final int STOP_REASON_CONSTRAINT_DEVICE_IDLE = 6;
    /** AOSP JobParameters.java: STOP_REASON_CONSTRAINT_STORAGE_NOT_LOW. */
    public static final int STOP_REASON_CONSTRAINT_STORAGE_NOT_LOW = 7;
    /** AOSP JobParameters.java: STOP_REASON_QUOTA. */
    public static final int STOP_REASON_QUOTA = 8;
    /** AOSP JobParameters.java: STOP_REASON_BACKGROUND_RESTRICTION. */
    public static final int STOP_REASON_BACKGROUND_RESTRICTION = 9;
    /** AOSP JobParameters.java: STOP_REASON_USER. */
    public static final int STOP_REASON_USER = 10;
    /** AOSP JobParameters.java: STOP_REASON_APP_STANDBY. */
    public static final int STOP_REASON_APP_STANDBY = 11;
    /** AOSP JobParameters.java: STOP_REASON_SYSTEM_PROCESSING. */
    public static final int STOP_REASON_SYSTEM_PROCESSING = 12;
    /** AOSP JobParameters.java: STOP_REASON_PREEMPT. */
    public static final int STOP_REASON_PREEMPT = 13;
    /** AOSP JobParameters.java: STOP_REASON_TIMEOUT_ABANDONED. */
    public static final int STOP_REASON_TIMEOUT_ABANDONED = 14;
    /** AOSP JobParameters.java: STOP_REASON_DEVICE_THERMAL. */
    public static final int STOP_REASON_DEVICE_THERMAL = 15;

    private final int mJobId;
    private final PersistableBundle mExtras;
    private final Network mNetwork;
    private final int mStopReason;
    private final Uri[] mTriggeredContentUris;
    private final String[] mTriggeredContentAuthorities;
    private final boolean mExpedited;
    private final ArrayDeque<JobWorkItem> mWorkQueue = new ArrayDeque<>();

    /** Package-private: built by the shell's job dispatcher, if one lands. */
    JobParameters(int jobId, PersistableBundle extras, Network network,
            int stopReason, Uri[] triggeredUris,
            String[] triggeredAuthorities, boolean expedited) {
        mJobId = jobId;
        mExtras = extras;
        mNetwork = network;
        mStopReason = stopReason;
        mTriggeredContentUris = triggeredUris;
        mTriggeredContentAuthorities = triggeredAuthorities;
        mExpedited = expedited;
    }

    /** AOSP JobParameters.getJobId. */
    public int getJobId() {
        return mJobId;
    }

    /** AOSP JobParameters.getExtras. */
    public PersistableBundle getExtras() {
        return mExtras;
    }

    /** AOSP JobParameters.getNetwork. */
    public Network getNetwork() {
        return mNetwork;
    }

    /** AOSP JobParameters.getStopReason. */
    public int getStopReason() {
        return mStopReason;
    }

    /** AOSP JobParameters.getTriggeredContentUris. */
    public Uri[] getTriggeredContentUris() {
        return mTriggeredContentUris;
    }

    /** AOSP JobParameters.getTriggeredContentAuthorities. */
    public String[] getTriggeredContentAuthorities() {
        return mTriggeredContentAuthorities;
    }

    /** AOSP JobParameters.isExpedited. */
    public boolean isExpedited() {
        return mExpedited;
    }

    /** AOSP JobParameters.dequeueWork: next queued item, or null. */
    public JobWorkItem dequeueWork() {
        synchronized (mWorkQueue) {
            return mWorkQueue.poll();
        }
    }

    /** AOSP JobParameters.completeWork: mark an item done. */
    public void completeWork(JobWorkItem arg0) {
        // No system callback runs, so only the watermark moves.
    }

    /** AOSP JobParameters.CREATOR: no parceling, fresh instance per unparcel. */
    public static final Parcelable.Creator<JobParameters> CREATOR =
            new Parcelable.Creator<JobParameters>() {
                @Override
                public JobParameters createFromParcel(Parcel arg0) {
                    return new JobParameters(0, null, null, STOP_REASON_UNDEFINED,
                            null, null, false);
                }

                @Override
                public JobParameters[] newArray(int arg0) {
                    return new JobParameters[arg0];
                }
            };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel arg0, int arg1) {
        // No Binder driver runs, so JobParameters is never parceled.
    }
}
