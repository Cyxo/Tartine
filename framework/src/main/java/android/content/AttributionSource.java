package android.content;

import android.os.IBinder;
import android.os.Process;

/**
 * AOSP {@code android.content.AttributionSource}: the package/uid identity a
 * call is attributed to. The shell attributes everything to the launched
 * guest package, so {@code Context.getAttributionSource()} carries that
 * package name, its (unset) attribution tag and the guest process uid/pid.
 */
public final class AttributionSource {
    private final int uid;
    private final int pid;
    private final String packageName;
    private final String attributionTag;

    private AttributionSource(Builder builder) {
        uid = builder.uid;
        pid = builder.pid;
        packageName = builder.packageName;
        attributionTag = builder.attributionTag;
    }

    /** AOSP AttributionSource.getUid. */
    public int getUid() {
        return uid;
    }

    /** AOSP AttributionSource.getPid. */
    public int getPid() {
        return pid;
    }

    /** AOSP AttributionSource.getPackageName. */
    public String getPackageName() {
        return packageName;
    }

    /** AOSP AttributionSource.getAttributionTag. */
    public String getAttributionTag() {
        return attributionTag;
    }

    /** The shell runs no binder IPC, so there is no attribution token. */
    public IBinder getToken() {
        return null;
    }

    /** AOSP AttributionSource.isRenounced: shell attributions are not. */
    public boolean isRenounced() {
        return false;
    }

    /** AOSP AttributionSource.Builder. */
    public static final class Builder {
        private int uid = Process.myUid();
        private int pid = Process.myPid();
        private String packageName;
        private String attributionTag;

        public Builder() {
        }

        public Builder(String packageName) {
            this.packageName = packageName;
        }

        public Builder(AttributionSource source) {
            uid = source.uid;
            pid = source.pid;
            packageName = source.packageName;
            attributionTag = source.attributionTag;
        }

        public Builder setUid(int uid) {
            this.uid = uid;
            return this;
        }

        public Builder setPid(int pid) {
            this.pid = pid;
            return this;
        }

        public Builder setPackageName(String packageName) {
            this.packageName = packageName;
            return this;
        }

        public Builder setAttributionTag(String attributionTag) {
            this.attributionTag = attributionTag;
            return this;
        }

        public AttributionSource build() {
            return new AttributionSource(this);
        }
    }
}
