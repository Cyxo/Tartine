package android.app;

import android.os.Process;
import java.util.Collections;
import java.util.List;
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
