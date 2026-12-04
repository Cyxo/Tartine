package android.app.job;

import android.content.ComponentName;
import android.net.NetworkRequest;
import android.os.PersistableBundle;
import java.util.ArrayList;
import java.util.List;

/**
 * Tartine: JobInfo data holder. Ported per-field from
 * aosp-frameworks-base/core/java/android/app/job/JobInfo.java (AOSP): every
 * builder setter records the value and {@link Builder#build} snapshots it, so
 * the scheduler and services observe exactly what the guest configured. The
 * shell's {@link JobScheduler} keeps these objects as its pending work.
 */
public class JobInfo {

    /** AOSP JobInfo.java: NETWORK_TYPE_NONE. */
    public static final int NETWORK_TYPE_NONE = 0;
    /** AOSP JobInfo.java: NETWORK_TYPE_ANY. */
    public static final int NETWORK_TYPE_ANY = 1;
    /** AOSP JobInfo.java: NETWORK_TYPE_UNMETERED. */
    public static final int NETWORK_TYPE_UNMETERED = 2;
    /** AOSP JobInfo.java: NETWORK_TYPE_NOT_ROAMING. */
    public static final int NETWORK_TYPE_NOT_ROAMING = 3;
    /** AOSP JobInfo.java: NETWORK_TYPE_METERED. */
    public static final int NETWORK_TYPE_METERED = 4;
    /** AOSP JobInfo.java: NETWORK_TYPE_CELLULAR. */
    public static final int NETWORK_TYPE_CELLULAR = 5;

    /** AOSP JobInfo.java: DEFAULT_PRIORITY. */
    public static final int DEFAULT_PRIORITY = 0;
    /** AOSP JobInfo.java: PRIORITY_MIN. */
    public static final int PRIORITY_MIN = -2;
    /** AOSP JobInfo.java: PRIORITY_LOW. */
    public static final int PRIORITY_LOW = -1;
    /** AOSP JobInfo.java: PRIORITY_DEFAULT. */
    public static final int PRIORITY_DEFAULT = 0;
    /** AOSP JobInfo.java: PRIORITY_HIGH. */
    public static final int PRIORITY_HIGH = 1;
    /** AOSP JobInfo.java: PRIORITY_MAX. */
    public static final int PRIORITY_MAX = 2;

    /** AOSP JobInfo.java: BACKOFF_POLICY_LINEAR. */
    public static final int BACKOFF_POLICY_LINEAR = 0;
    /** AOSP JobInfo.java: BACKOFF_POLICY_EXPONENTIAL. */
    public static final int BACKOFF_POLICY_EXPONENTIAL = 1;
    /** AOSP JobInfo.java: DEFAULT_INITIAL_BACKOFF_MILLIS. */
    public static final long DEFAULT_INITIAL_BACKOFF_MILLIS = 30 * 1000L;
    /** AOSP JobInfo.java: MAX_BACKOFF_DELAY_MILLIS. */
    public static final long MAX_BACKOFF_DELAY_MILLIS = 5 * 60 * 60 * 1000L;

    /** AOSP JobInfo.java: DEFAULT_LINEAR_BACKOFF_DELAY_MILLIS. */
    public static final long DEFAULT_LINEAR_BACKOFF_DELAY_MILLIS = 30000L;
    /** AOSP JobInfo.java: DEFAULT_EXPONENTIAL_BACKOFF_DELAY_MILLIS. */
    public static final long DEFAULT_EXPONENTIAL_BACKOFF_DELAY_MILLIS = 30000L;
    /** AOSP JobInfo.java: MIN_PERIODIC_INTERVAL_MILLIS. */
    public static final long MIN_PERIODIC_INTERVAL_MILLIS = 15 * 60 * 1000L;
    /** AOSP JobInfo.java: MIN_PERIODIC_FLEX_MILLIS. */
    public static final long MIN_PERIODIC_FLEX_MILLIS = 5 * 60 * 1000L;

    private final int mJobId;
    private final ComponentName mService;
    private final PersistableBundle mExtras;
    private final int mPriority;
    private final int mNetworkType;
    private final NetworkRequest mRequiredNetwork;
    private final long mMinLatencyMillis;
    private final long mMaxExecutionDelayMillis;
    private final boolean mIsPeriodic;
    private final long mIntervalMillis;
    private final long mFlexMillis;
    private final boolean mIsPersisted;
    private final boolean mRequiresCharging;
    private final boolean mRequiresDeviceIdle;
    private final boolean mRequiresBatteryNotLow;
    private final boolean mRequiresStorageNotLow;
    private final boolean mExpedited;
    private final boolean mImportantWhileForeground;
    private final boolean mPrefetch;
    private final long mInitialBackoffMillis;
    private final int mBackoffPolicy;
    private final long mTriggerContentUpdateDelay;
    private final long mTriggerContentMaxDelay;
    private final List<TriggerContentUri> mTriggerContentUris;

    private JobInfo(Builder builder) {
        mJobId = builder.mJobId;
        mService = builder.mService;
        mExtras = builder.mExtras;
        mPriority = builder.mPriority;
        mNetworkType = builder.mNetworkType;
        mRequiredNetwork = builder.mRequiredNetwork;
        mMinLatencyMillis = builder.mMinLatencyMillis;
        mMaxExecutionDelayMillis = builder.mMaxExecutionDelayMillis;
        mIsPeriodic = builder.mIsPeriodic;
        mIntervalMillis = builder.mIntervalMillis;
        mFlexMillis = builder.mFlexMillis;
        mIsPersisted = builder.mIsPersisted;
        mRequiresCharging = builder.mRequiresCharging;
        mRequiresDeviceIdle = builder.mRequiresDeviceIdle;
        mRequiresBatteryNotLow = builder.mRequiresBatteryNotLow;
        mRequiresStorageNotLow = builder.mRequiresStorageNotLow;
        mExpedited = builder.mExpedited;
        mImportantWhileForeground = builder.mImportantWhileForeground;
        mPrefetch = builder.mPrefetch;
        mInitialBackoffMillis = builder.mInitialBackoffMillis;
        mBackoffPolicy = builder.mBackoffPolicy;
        mTriggerContentUpdateDelay = builder.mTriggerContentUpdateDelay;
        mTriggerContentMaxDelay = builder.mTriggerContentMaxDelay;
        mTriggerContentUris = new ArrayList<>(builder.mTriggerContentUris);
    }

    /** AOSP JobInfo.getId: the client-assigned job identifier. */
    public int getId() {
        return mJobId;
    }

    /** AOSP JobInfo.getService: the service that runs the job. */
    public ComponentName getService() {
        return mService;
    }

    /** AOSP JobInfo.getExtras: the opaque extras bundle. */
    public PersistableBundle getExtras() {
        return mExtras;
    }

    /** AOSP JobInfo.getPriority. */
    public int getPriority() {
        return mPriority;
    }

    /** AOSP JobInfo.getNetworkType. */
    public int getNetworkType() {
        return mNetworkType;
    }

    /** AOSP JobInfo.getRequiredNetwork. */
    public NetworkRequest getRequiredNetwork() {
        return mRequiredNetwork;
    }

    /** AOSP JobInfo.getMinLatencyMillis. */
    public long getMinLatencyMillis() {
        return mMinLatencyMillis;
    }

    /** AOSP JobInfo.getMaxExecutionDelayMillis. */
    public long getMaxExecutionDelayMillis() {
        return mMaxExecutionDelayMillis;
    }

    /** AOSP JobInfo.isPeriodic. */
    public boolean isPeriodic() {
        return mIsPeriodic;
    }

    /** AOSP JobInfo.isPersisted. */
    public boolean isPersisted() {
        return mIsPersisted;
    }

    /** AOSP JobInfo.getIntervalMillis. */
    public long getIntervalMillis() {
        return mIntervalMillis;
    }

    /** AOSP JobInfo.getFlexMillis. */
    public long getFlexMillis() {
        return mFlexMillis;
    }

    /** AOSP JobInfo.isRequireCharging. */
    public boolean isRequireCharging() {
        return mRequiresCharging;
    }

    /** AOSP JobInfo.isRequireDeviceIdle. */
    public boolean isRequireDeviceIdle() {
        return mRequiresDeviceIdle;
    }

    /** AOSP JobInfo.isRequireBatteryNotLow. */
    public boolean isRequireBatteryNotLow() {
        return mRequiresBatteryNotLow;
    }

    /** AOSP JobInfo.isRequireStorageNotLow. */
    public boolean isRequireStorageNotLow() {
        return mRequiresStorageNotLow;
    }

    /** AOSP JobInfo.isExpedited. */
    public boolean isExpedited() {
        return mExpedited;
    }

    /** AOSP JobInfo.isImportantWhileForeground. */
    public boolean isImportantWhileForeground() {
        return mImportantWhileForeground;
    }

    /** AOSP JobInfo.isPrefetch. */
    public boolean isPrefetch() {
        return mPrefetch;
    }

    /** AOSP JobInfo.getInitialBackoffMillis. */
    public long getInitialBackoffMillis() {
        return mInitialBackoffMillis;
    }

    /** AOSP JobInfo.getBackoffPolicy. */
    public int getBackoffPolicy() {
        return mBackoffPolicy;
    }

    /** AOSP JobInfo.getTriggerContentUpdateDelay. */
    public long getTriggerContentUpdateDelay() {
        return mTriggerContentUpdateDelay;
    }

    /** AOSP JobInfo.getTriggerContentMaxDelay. */
    public long getTriggerContentMaxDelay() {
        return mTriggerContentMaxDelay;
    }

    /** AOSP JobInfo.getTriggerContentUris. */
    public List<TriggerContentUri> getTriggerContentUris() {
        return mTriggerContentUris;
    }

    /**
     * AOSP JobInfo.TriggerContentUri: one content-observer trigger and its
     * notify-descendants flag.
     */
    public static final class TriggerContentUri {

        /** AOSP JobInfo.java: FLAG_NOTIFY_FOR_DESCENDANTS. */
        public static final int FLAG_NOTIFY_FOR_DESCENDANTS = 1;

        private final android.net.Uri mUri;
        private final int mFlags;

        public TriggerContentUri(android.net.Uri arg0, int arg1) {
            mUri = arg0;
            mFlags = arg1;
        }

        /** AOSP TriggerContentUri.getUri. */
        public android.net.Uri getUri() {
            return mUri;
        }

        /** AOSP TriggerContentUri.getFlags. */
        public int getFlags() {
            return mFlags;
        }
    }

    /**
     * AOSP JobInfo.Builder: a mutable builder whose setters return
     * {@code this} so calls chain, mirroring AOSP's fluent surface.
     */
    public static final class Builder {

        private int mJobId;
        private final ComponentName mService;
        private PersistableBundle mExtras = PersistableBundle.EMPTY;
        private int mPriority = DEFAULT_PRIORITY;
        private int mNetworkType = NETWORK_TYPE_NONE;
        private NetworkRequest mRequiredNetwork;
        private long mMinLatencyMillis;
        private long mMaxExecutionDelayMillis;
        private boolean mIsPeriodic;
        private long mIntervalMillis;
        private long mFlexMillis;
        private boolean mIsPersisted;
        private boolean mRequiresCharging;
        private boolean mRequiresDeviceIdle;
        private boolean mRequiresBatteryNotLow;
        private boolean mRequiresStorageNotLow;
        private boolean mExpedited;
        private boolean mImportantWhileForeground;
        private boolean mPrefetch;
        private long mInitialBackoffMillis = DEFAULT_INITIAL_BACKOFF_MILLIS;
        private int mBackoffPolicy = BACKOFF_POLICY_EXPONENTIAL;
        private long mTriggerContentUpdateDelay = -1;
        private long mTriggerContentMaxDelay = -1;
        private final List<TriggerContentUri> mTriggerContentUris =
                new ArrayList<>();

        /** AOSP JobInfo.Builder(int, ComponentName). */
        public Builder(int arg0, ComponentName arg1) {
            if (arg1 == null) {
                throw new NullPointerException("Job service must be non-null");
            }
            mJobId = arg0;
            mService = arg1;
        }

        /** AOSP Builder.setExtras. */
        public Builder setExtras(PersistableBundle arg0) {
            mExtras = arg0 == null ? PersistableBundle.EMPTY : arg0;
            return this;
        }

        /** AOSP Builder.setPriority. */
        public Builder setPriority(int arg0) {
            mPriority = arg0;
            return this;
        }

        /** AOSP Builder.setRequiresCharging. */
        public Builder setRequiresCharging(boolean arg0) {
            mRequiresCharging = arg0;
            return this;
        }

        /** AOSP Builder.setRequiresDeviceIdle. */
        public Builder setRequiresDeviceIdle(boolean arg0) {
            mRequiresDeviceIdle = arg0;
            return this;
        }

        /** AOSP Builder.setRequiresBatteryNotLow. */
        public Builder setRequiresBatteryNotLow(boolean arg0) {
            mRequiresBatteryNotLow = arg0;
            return this;
        }

        /** AOSP Builder.setRequiresStorageNotLow. */
        public Builder setRequiresStorageNotLow(boolean arg0) {
            mRequiresStorageNotLow = arg0;
            return this;
        }

        /** AOSP Builder.setRequiredNetworkType. */
        public Builder setRequiredNetworkType(int arg0) {
            mNetworkType = arg0;
            return this;
        }

        /** AOSP Builder.setRequiredNetwork. */
        public Builder setRequiredNetwork(NetworkRequest arg0) {
            mRequiredNetwork = arg0;
            return this;
        }

        /** AOSP Builder.setMinimumLatency. */
        public Builder setMinimumLatency(long arg0) {
            mMinLatencyMillis = arg0;
            return this;
        }

        /** AOSP Builder.setOverrideDeadline. */
        public Builder setOverrideDeadline(long arg0) {
            mMaxExecutionDelayMillis = arg0;
            return this;
        }

        /** AOSP Builder.setBackoffCriteria(long, int). */
        public Builder setBackoffCriteria(long arg0, int arg1) {
            mInitialBackoffMillis = arg0;
            mBackoffPolicy = arg1;
            return this;
        }

        /** AOSP Builder.setPersisted. */
        public Builder setPersisted(boolean arg0) {
            mIsPersisted = arg0;
            return this;
        }

        /** AOSP Builder.setExpedited. */
        public Builder setExpedited(boolean arg0) {
            mExpedited = arg0;
            return this;
        }

        /** AOSP Builder.setImportantWhileForeground. */
        public Builder setImportantWhileForeground(boolean arg0) {
            mImportantWhileForeground = arg0;
            return this;
        }

        /** AOSP Builder.setPrefetch. */
        public Builder setPrefetch(boolean arg0) {
            mPrefetch = arg0;
            return this;
        }

        /** AOSP Builder.addTriggerContentUri. */
        public Builder addTriggerContentUri(TriggerContentUri arg0) {
            mTriggerContentUris.add(arg0);
            return this;
        }

        /** AOSP Builder.setTriggerContentUpdateDelay. */
        public Builder setTriggerContentUpdateDelay(long arg0) {
            mTriggerContentUpdateDelay = arg0;
            return this;
        }

        /** AOSP Builder.setTriggerContentMaxDelay. */
        public Builder setTriggerContentMaxDelay(long arg0) {
            mTriggerContentMaxDelay = arg0;
            return this;
        }

        /**
         * AOSP Builder.setPeriodic(long, long): records the interval and
         * flex; AOSP's minimum-interval clamping is applied on the device,
         * which the shell has no reason to enforce while no periodic alarm
         * exists.
         */
        public Builder setPeriodic(long arg0, long arg1) {
            mIsPeriodic = true;
            mIntervalMillis = arg0;
            mFlexMillis = arg1;
            return this;
        }

        /** AOSP Builder.setPeriodic(long): flex defaults to the interval. */
        public Builder setPeriodic(long arg0) {
            return setPeriodic(arg0, arg0);
        }

        /** AOSP Builder.build: snapshot the accumulated configuration. */
        public JobInfo build() {
            return new JobInfo(this);
        }
    }
}
