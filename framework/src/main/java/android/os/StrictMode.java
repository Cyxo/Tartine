package android.os;

import java.util.concurrent.Executor;

/**
 * AOSP {@code android.os.StrictMode} policy surface.
 *
 * <p>The shell records the thread/vm policies apps install (Firebase builds
 * its executor policies through {@code ThreadPolicy.Builder}) and answers
 * them back, but desktop execution does not run the Android disk/network/
 * leak detectors, so the penalties never fire. The policy objects keep the
 * AOSP builder semantics: detection bits are set by {@code detect*}, cleared
 * by {@code permit*}, and {@code LAX} is the empty policy.
 */
public final class StrictMode {
    private StrictMode() {
    }

    private static final int DETECT_DISK_READS = 1;
    private static final int DETECT_DISK_WRITES = 1 << 1;
    private static final int DETECT_NETWORK = 1 << 2;
    private static final int DETECT_RESOURCE_MISMATCHES = 1 << 3;
    private static final int DETECT_UNBUFFERED_IO = 1 << 4;
    private static final int DETECT_CUSTOM = 1 << 5;
    private static final int DETECT_ALL = DETECT_DISK_READS | DETECT_DISK_WRITES
            | DETECT_NETWORK | DETECT_RESOURCE_MISMATCHES
            | DETECT_UNBUFFERED_IO | DETECT_CUSTOM;

    private static final int VM_DETECT_LEAKED_SQL_LITE = 1;
    private static final int VM_DETECT_LEAKED_CLOSABLE = 1 << 1;
    private static final int VM_DETECT_ACTIVITY_LEAKS = 1 << 2;
    private static final int VM_DETECT_LEAKED_REGISTRATION = 1 << 3;
    private static final int VM_DETECT_FILE_URI_EXPOSURE = 1 << 4;
    private static final int VM_DETECT_CLEARTEXT_NETWORK = 1 << 5;
    private static final int VM_DETECT_CONTENT_URI_PERMISSION = 1 << 6;
    private static final int VM_DETECT_UNTAGGED_SOCKETS = 1 << 7;
    private static final int VM_DETECT_NON_SDK_API = 1 << 8;
    private static final int VM_DETECT_IMPLICIT_DIRECT_BOOT = 1 << 9;
    private static final int VM_DETECT_INCORRECT_CONTEXT_USE = 1 << 10;
    private static final int VM_DETECT_UNSAFE_INTENT_LAUNCH = 1 << 11;
    private static final int VM_DETECT_ALL = VM_DETECT_LEAKED_SQL_LITE
            | VM_DETECT_LEAKED_CLOSABLE | VM_DETECT_ACTIVITY_LEAKS
            | VM_DETECT_LEAKED_REGISTRATION | VM_DETECT_FILE_URI_EXPOSURE
            | VM_DETECT_CLEARTEXT_NETWORK | VM_DETECT_CONTENT_URI_PERMISSION
            | VM_DETECT_UNTAGGED_SOCKETS | VM_DETECT_NON_SDK_API
            | VM_DETECT_IMPLICIT_DIRECT_BOOT | VM_DETECT_INCORRECT_CONTEXT_USE
            | VM_DETECT_UNSAFE_INTENT_LAUNCH;

    private static final ThreadLocal<ThreadPolicy> THREAD_POLICY =
            ThreadLocal.withInitial(() -> ThreadPolicy.LAX);
    private static volatile VmPolicy vmPolicy = VmPolicy.LAX;

    /** AOSP StrictMode.setThreadPolicy. */
    public static void setThreadPolicy(ThreadPolicy policy) {
        THREAD_POLICY.set(policy == null ? ThreadPolicy.LAX : policy);
    }

    /** AOSP StrictMode.getThreadPolicy. */
    public static ThreadPolicy getThreadPolicy() {
        return THREAD_POLICY.get();
    }

    /** AOSP StrictMode.allowThreadDiskReads. */
    public static ThreadPolicy allowThreadDiskReads() {
        ThreadPolicy old = getThreadPolicy();
        setThreadPolicy(new ThreadPolicy.Builder(old).permitDiskReads()
                .build());
        return old;
    }

    /** AOSP StrictMode.allowThreadDiskWrites. */
    public static ThreadPolicy allowThreadDiskWrites() {
        ThreadPolicy old = getThreadPolicy();
        setThreadPolicy(new ThreadPolicy.Builder(old).permitDiskWrites()
                .build());
        return old;
    }

    /** AOSP StrictMode.noteSlowCall; the desktop has no penalty backend. */
    public static void noteSlowCall(String name) {
        // Detection/penalty execution is not modelled; the call is a no-op.
    }

    /** AOSP StrictMode.setVmPolicy. */
    public static void setVmPolicy(VmPolicy policy) {
        vmPolicy = policy == null ? VmPolicy.LAX : policy;
    }

    /** AOSP StrictMode.getVmPolicy. */
    public static VmPolicy getVmPolicy() {
        return vmPolicy;
    }

    /** AOSP StrictMode.ThreadPolicy. */
    public static final class ThreadPolicy {
        public static final ThreadPolicy LAX = new ThreadPolicy(0);

        final int mask;

        private ThreadPolicy(int policyMask) {
            mask = policyMask;
        }

        @Override
        public String toString() {
            return "[StrictMode.ThreadPolicy; mask=" + mask + "]";
        }

        /** AOSP StrictMode.ThreadPolicy.Builder. */
        public static final class Builder {
            private int mask;

            public Builder() {
            }

            public Builder(ThreadPolicy policy) {
                mask = policy.mask;
            }

            public Builder detectAll() {
                mask |= DETECT_ALL;
                return this;
            }

            public Builder detectDiskReads() {
                mask |= DETECT_DISK_READS;
                return this;
            }

            public Builder detectDiskWrites() {
                mask |= DETECT_DISK_WRITES;
                return this;
            }

            public Builder detectNetwork() {
                mask |= DETECT_NETWORK;
                return this;
            }

            public Builder detectResourceMismatches() {
                mask |= DETECT_RESOURCE_MISMATCHES;
                return this;
            }

            public Builder detectUnbufferedIo() {
                mask |= DETECT_UNBUFFERED_IO;
                return this;
            }

            public Builder detectCustomSlowCalls() {
                mask |= DETECT_CUSTOM;
                return this;
            }

            public Builder permitAll() {
                mask &= ~DETECT_ALL;
                return this;
            }

            public Builder permitDiskReads() {
                mask &= ~DETECT_DISK_READS;
                return this;
            }

            public Builder permitDiskWrites() {
                mask &= ~DETECT_DISK_WRITES;
                return this;
            }

            public Builder permitNetwork() {
                mask &= ~DETECT_NETWORK;
                return this;
            }

            public Builder permitResourceMismatches() {
                mask &= ~DETECT_RESOURCE_MISMATCHES;
                return this;
            }

            public Builder permitUnbufferedIo() {
                mask &= ~DETECT_UNBUFFERED_IO;
                return this;
            }

            public Builder permitCustomSlowCalls() {
                mask &= ~DETECT_CUSTOM;
                return this;
            }

            public Builder penaltyAll() {
                return this;
            }

            public Builder penaltyDialog() {
                return this;
            }

            public Builder penaltyDeath() {
                return this;
            }

            public Builder penaltyDeathOnNetwork() {
                return this;
            }

            public Builder penaltyDropBox() {
                return this;
            }

            public Builder penaltyFlashScreen() {
                return this;
            }

            public Builder penaltyLog() {
                return this;
            }

            public Builder penaltyListener(Executor executor,
                    OnThreadViolationListener listener) {
                return this;
            }

            public ThreadPolicy build() {
                return new ThreadPolicy(mask);
            }
        }
    }

    /** AOSP StrictMode.VmPolicy. */
    public static final class VmPolicy {
        public static final VmPolicy LAX = new VmPolicy(0);

        final int mask;

        private VmPolicy(int policyMask) {
            mask = policyMask;
        }

        @Override
        public String toString() {
            return "[StrictMode.VmPolicy; mask=" + mask + "]";
        }

        /** AOSP StrictMode.VmPolicy.Builder. */
        public static final class Builder {
            private int mask;

            public Builder() {
            }

            public Builder(VmPolicy policy) {
                mask = policy.mask;
            }

            public Builder detectAll() {
                mask |= VM_DETECT_ALL;
                return this;
            }

            public Builder detectLeakedSqlLiteObjects() {
                mask |= VM_DETECT_LEAKED_SQL_LITE;
                return this;
            }

            public Builder detectLeakedClosableObjects() {
                mask |= VM_DETECT_LEAKED_CLOSABLE;
                return this;
            }

            public Builder detectActivityLeaks() {
                mask |= VM_DETECT_ACTIVITY_LEAKS;
                return this;
            }

            public Builder detectLeakedRegistrationObjects() {
                mask |= VM_DETECT_LEAKED_REGISTRATION;
                return this;
            }

            public Builder detectFileUriExposure() {
                mask |= VM_DETECT_FILE_URI_EXPOSURE;
                return this;
            }

            public Builder detectCleartextNetwork() {
                mask |= VM_DETECT_CLEARTEXT_NETWORK;
                return this;
            }

            public Builder detectContentUriWithoutPermission() {
                mask |= VM_DETECT_CONTENT_URI_PERMISSION;
                return this;
            }

            public Builder detectUntaggedSockets() {
                mask |= VM_DETECT_UNTAGGED_SOCKETS;
                return this;
            }

            public Builder detectNonSdkApiUsage() {
                mask |= VM_DETECT_NON_SDK_API;
                return this;
            }

            public Builder detectImplicitDirectBoot() {
                mask |= VM_DETECT_IMPLICIT_DIRECT_BOOT;
                return this;
            }

            public Builder detectIncorrectContextUse() {
                mask |= VM_DETECT_INCORRECT_CONTEXT_USE;
                return this;
            }

            public Builder detectUnsafeIntentLaunch() {
                mask |= VM_DETECT_UNSAFE_INTENT_LAUNCH;
                return this;
            }

            public Builder penaltyAll() {
                return this;
            }

            public Builder penaltyDeath() {
                return this;
            }

            public Builder penaltyDeathOnCleartextNetwork() {
                return this;
            }

            public Builder penaltyDeathOnFileUriExposure() {
                return this;
            }

            public Builder penaltyDropBox() {
                return this;
            }

            public Builder penaltyLog() {
                return this;
            }

            public Builder penaltyListener(Executor executor,
                    OnVmViolationListener listener) {
                return this;
            }

            public Builder setClassInstanceLimit(Class<?> klass, int limit) {
                return this;
            }

            public VmPolicy build() {
                return new VmPolicy(mask);
            }
        }
    }

    /** AOSP StrictMode.OnThreadViolationListener. */
    public interface OnThreadViolationListener {
        void onThreadViolation(Violation violation);
    }

    /** AOSP StrictMode.OnVmViolationListener. */
    public interface OnVmViolationListener {
        void onVmViolation(Violation violation);
    }

    /** AOSP StrictMode.Violation; no desktop detector raises one. */
    public static class Violation extends Throwable {
        public Violation(String message) {
            super(message);
        }
    }
}
