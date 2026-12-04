package android.app.job;

import android.content.Intent;
import android.os.Parcel;
import android.os.Parcelable;

/**
 * Tartine: one unit of work attached to a {@link JobInfo}. Ported per-field
 * from aosp-frameworks-base/core/java/android/app/job/JobWorkItem.java (AOSP).
 * The shell's {@link JobScheduler} queues these and hands them out through
 * {@link JobParameters#dequeueWork()}.
 */
public class JobWorkItem implements Parcelable {

    private final Intent mIntent;
    private int mDeliveryCount;

    /** AOSP JobWorkItem(Intent). */
    public JobWorkItem(Intent arg0) {
        mIntent = arg0;
    }

    /** AOSP JobWorkItem.getIntent: the work's intent payload. */
    public Intent getIntent() {
        return mIntent;
    }

    /** AOSP JobWorkItem.getDeliveryCount: how often the item was delivered. */
    public int getDeliveryCount() {
        return mDeliveryCount;
    }

    /** AOSP JobWorkItem.incrementDeliveryCount. */
    public void incrementDeliveryCount() {
        mDeliveryCount++;
    }

    /** AOSP JobWorkItem.CREATOR: no parceling, fresh instance per unparcel. */
    public static final Parcelable.Creator<JobWorkItem> CREATOR =
            new Parcelable.Creator<JobWorkItem>() {
                @Override
                public JobWorkItem createFromParcel(Parcel arg0) {
                    return new JobWorkItem(null);
                }

                @Override
                public JobWorkItem[] newArray(int arg0) {
                    return new JobWorkItem[arg0];
                }
            };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel arg0, int arg1) {
        // No Binder driver runs, so a JobWorkItem is never parceled.
    }
}
