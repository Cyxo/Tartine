package android.os;

import java.util.Locale;

/**
 * AOSP {@code android.os.Process} identity and priority surface. Tartine runs
 * one guest app per host JVM, so the host process *is* the app process:
 * ids come from {@link ProcessHandle} and thread priorities map onto
 * {@link Thread}. Signals and kills are inert — a guest must not terminate
 * the host that displays it.
 */
public final class Process {

    public static final int THREAD_PRIORITY_DEFAULT = 0;
    public static final int THREAD_PRIORITY_LOWEST = 19;
    public static final int THREAD_PRIORITY_BACKGROUND = 10;
    public static final int THREAD_PRIORITY_FOREGROUND = -2;
    public static final int THREAD_PRIORITY_DISPLAY = -4;
    public static final int THREAD_PRIORITY_URGENT_DISPLAY = -8;
    public static final int THREAD_PRIORITY_AUDIO = -16;
    public static final int THREAD_PRIORITY_URGENT_AUDIO = -19;
    public static final int THREAD_PRIORITY_MORE_FAVORABLE = -1;
    public static final int THREAD_PRIORITY_LESS_FAVORABLE = 1;

    private Process() {
    }

    /** AOSP Process.myPid: the host JVM process id. */
    public static int myPid() {
        return (int) ProcessHandle.current().pid();
    }

    /** AOSP Process.myTid: the calling thread's id. */
    public static int myTid() {
        return (int) Thread.currentThread().getId();
    }

    /** AOSP app uid; one sandboxed app per process, so a stable app uid. */
    public static int myUid() {
        return 10000;
    }

    /** AOSP Process.myPpid: the host's parent process id, or 0. */
    public static int myPpid() {
        return ProcessHandle.current().parent()
                .map(parent -> (int) parent.pid()).orElse(0);
    }

    /** AOSP Process.myUserHandle: the single foreground user. */
    public static UserHandle myUserHandle() {
        return new UserHandle();
    }

    /** AOSP Process.isIsolated: the guest is a normal app process. */
    public static boolean isIsolated() {
        return false;
    }

    /** AOSP Process.isSdkSandbox: Tartine is the app process, not a sandbox. */
    public static boolean isSdkSandbox() {
        return false;
    }

    /** AOSP Process.is64Bit: follows the host JVM data model. */
    public static boolean is64Bit() {
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        return arch.contains("64");
    }

    /**
     * AOSP Process.getStartUptimeMillis: the process start time on the
     * elapsed-realtime clock (Sentry anchors its app-start span to it).
     */
    public static long getStartUptimeMillis() {
        long startedAt = java.lang.management.ManagementFactory
                .getRuntimeMXBean().getStartTime();
        long ageMs = Math.max(0, System.currentTimeMillis() - startedAt);
        return SystemClock.elapsedRealtime() - ageMs;
    }

    /** AOSP Process.supportsProcesses: the host is a full JVM. */
    public static boolean supportsProcesses() {
        return true;
    }

    /** AOSP Process.getThreadPriority: the Java priority of this thread. */
    public static int getThreadPriority(int tid) {
        return Thread.currentThread().getPriority();
    }

    /** AOSP Process.setThreadPriority: clamp to the Java priority range. */
    public static void setThreadPriority(int priority) {
        setThreadPriority(myTid(), priority);
    }

    /** AOSP Process.setThreadPriority(tid, priority): Java priority mapping. */
    public static void setThreadPriority(int tid, int priority) {
        int javaPriority = Thread.NORM_PRIORITY
                + (priority < 0 ? -1 : priority > 0 ? 1 : 0);
        Thread.currentThread().setPriority(Math.max(Thread.MIN_PRIORITY,
                Math.min(Thread.MAX_PRIORITY, javaPriority)));
    }

    /** Signals are a host boundary: deliberately inert. */
    public static void sendSignal(int pid, int signal) {
    }

    /** AOSP Process.sendSignalQuiet: same inert boundary. */
    public static void sendSignalQuiet(int pid, int signal) {
    }

    /** A guest exit request must not kill the host JVM: inert. */
    public static void killProcess(int pid) {
    }
}
