package android.app;

import android.graphics.Bitmap;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.Process;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import tartine.fw.PackageConfig;

/**
 * AOSP {@code ActivityManager} process surface. Tartine hosts exactly one
 * guest app per JVM, so {@link #getRunningAppProcesses} answers that single
 * process — the shape apps use to learn their own process name (bunq's
 * MainApplication gates its main-process init on it).
 */
public class ActivityManager {

    public static final int IMPORTANCE_FOREGROUND = 100;
    public static final int IMPORTANCE_VISIBLE = 200;
    public static final int IMPORTANCE_SERVICE = 300;
    public static final int IMPORTANCE_CACHED = 400;
    public static final int PROCESS_STATE_TOP = 2;

    public ActivityManager() {
    }

    /** The one guest process, foreground, named after the launched package. */
    public List<RunningAppProcessInfo> getRunningAppProcesses() {
        String packageName = PackageConfig.packageName();
        if (packageName.isEmpty()) {
            packageName = "android";
        }
        RunningAppProcessInfo info = new RunningAppProcessInfo(packageName,
                Process.myPid(), Process.myUid());
        info.pkgList = new String[] {packageName};
        info.importance = IMPORTANCE_FOREGROUND;
        info.processState = PROCESS_STATE_TOP;
        return Collections.singletonList(info);
    }

    /** AOSP ActivityManager.getMemoryClass: a desktop-sized heap class. */
    public int getMemoryClass() {
        return 256;
    }

    /** AOSP ActivityManager.getLargeMemoryClass: large-heap sibling. */
    public int getLargeMemoryClass() {
        return 512;
    }

    /**
     * AOSP ActivityManager.getMyMemoryState: fill the caller's record with
     * this process's importance. The single guest process is the foreground
     * app, so it reports IMPORTANCE_FOREGROUND / PROCESS_STATE_TOP.
     */
    public static void getMyMemoryState(RunningAppProcessInfo outState) {
        RunningAppProcessInfo current = new ActivityManager()
                .getRunningAppProcesses().get(0);
        outState.processName = current.processName;
        outState.pid = current.pid;
        outState.uid = current.uid;
        outState.pkgList = current.pkgList;
        outState.importance = current.importance;
        outState.processState = current.processState;
        outState.lastTrimLevel = 0;
    }

    /** AOSP ActivityManager.isLowRamDevice: desktops are not low-RAM. */
    public boolean isLowRamDevice() {
        return false;
    }

    /**
     * AOSP ActivityManager.getMemoryInfo: the host heap answers the same
     * fields the platform fills from /proc/meminfo. totalMem is the JVM's
     * maximum heap, availMem what can still be allocated before it is
     * exhausted, and lowMemory trips under a 64 MiB threshold.
     */
    public void getMemoryInfo(MemoryInfo outInfo) {
        Runtime runtime = Runtime.getRuntime();
        long max = runtime.maxMemory();
        long used = runtime.totalMemory() - runtime.freeMemory();
        outInfo.totalMem = max;
        outInfo.availMem = Math.max(0L, max - used);
        outInfo.threshold = 64L * 1024L * 1024L;
        outInfo.lowMemory = outInfo.availMem < outInfo.threshold;
    }

    /** AOSP ActivityManager.MemoryInfo value record. */
    public static class MemoryInfo {
        public long availMem;
        public long totalMem;
        public long threshold;
        public boolean lowMemory;
    }

    /**
     * AOSP TaskDescription: metadata for the task switcher. The desktop
     * shell keeps the record for callers that set and inspect it; there is no
     * host recents surface to apply the colors or label to.
     */
    public static class TaskDescription implements Parcelable {
        public static final Parcelable.Creator<TaskDescription> CREATOR =
                new Parcelable.Creator<TaskDescription>() {
                    @Override
                    public TaskDescription createFromParcel(Parcel source) {
                        TaskDescription description = new TaskDescription();
                        description.readFromParcel(source);
                        return description;
                    }

                    @Override
                    public TaskDescription[] newArray(int size) {
                        return new TaskDescription[size];
                    }
                };

        private String mLabel;
        private Bitmap mIcon;
        private int mPrimaryColor;
        private int mBackgroundColor;
        private int mStatusBarColor;
        private int mNavigationBarColor;

        public TaskDescription() {
        }

        public TaskDescription(TaskDescription other) {
            if (other != null) {
                mLabel = other.mLabel;
                mIcon = other.mIcon;
                mPrimaryColor = other.mPrimaryColor;
                mBackgroundColor = other.mBackgroundColor;
                mStatusBarColor = other.mStatusBarColor;
                mNavigationBarColor = other.mNavigationBarColor;
            }
        }

        public TaskDescription(String label) {
            mLabel = label;
        }

        public TaskDescription(String label, Bitmap icon) {
            mLabel = label;
            mIcon = icon;
        }

        public TaskDescription(String label, Bitmap icon, int color) {
            this(label, icon);
            mPrimaryColor = color;
        }

        public TaskDescription(String label, int color) {
            this(label);
            mPrimaryColor = color;
        }

        public TaskDescription(String label, int primaryColor,
                int secondaryColor) {
            this(label);
            mPrimaryColor = primaryColor;
            mBackgroundColor = secondaryColor;
        }

        public String getLabel() {
            return mLabel;
        }

        public Bitmap getIcon() {
            return mIcon;
        }

        public int getPrimaryColor() {
            return mPrimaryColor;
        }

        public int getBackgroundColor() {
            return mBackgroundColor;
        }

        public int getStatusBarColor() {
            return mStatusBarColor;
        }

        public int getNavigationBarColor() {
            return mNavigationBarColor;
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeString(mLabel);
            dest.writeInt(mPrimaryColor);
            dest.writeInt(mBackgroundColor);
            dest.writeInt(mStatusBarColor);
            dest.writeInt(mNavigationBarColor);
        }

        public void readFromParcel(Parcel source) {
            mLabel = source.readString();
            mPrimaryColor = source.readInt();
            mBackgroundColor = source.readInt();
            mStatusBarColor = source.readInt();
            mNavigationBarColor = source.readInt();
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof TaskDescription that)) {
                return false;
            }
            return Objects.equals(mLabel, that.mLabel)
                    && mIcon == that.mIcon
                    && mPrimaryColor == that.mPrimaryColor
                    && mBackgroundColor == that.mBackgroundColor
                    && mStatusBarColor == that.mStatusBarColor
                    && mNavigationBarColor == that.mNavigationBarColor;
        }

        @Override
        public int hashCode() {
            return Objects.hash(mLabel, System.identityHashCode(mIcon),
                    mPrimaryColor, mBackgroundColor, mStatusBarColor,
                    mNavigationBarColor);
        }

        @Override
        public String toString() {
            return "TaskDescription{label=" + mLabel
                    + ", primaryColor=#" + Integer.toHexString(mPrimaryColor)
                    + ", backgroundColor=#"
                    + Integer.toHexString(mBackgroundColor)
                    + ", statusBarColor=#"
                    + Integer.toHexString(mStatusBarColor)
                    + ", navigationBarColor=#"
                    + Integer.toHexString(mNavigationBarColor) + "}";
        }
    }

    /** AOSP RunningAppProcessInfo: process name, pid and uid are the keys. */
    public static class RunningAppProcessInfo {
        public String processName;
        public int pid;
        public int uid;
        public String[] pkgList;
        public int importance;
        public int processState;
        public int lastTrimLevel;

        public RunningAppProcessInfo() {
        }

        public RunningAppProcessInfo(String name, int processPid,
                int processUid) {
            this.processName = name;
            this.pid = processPid;
            this.uid = processUid;
        }
    }
}
