package android.net;

import java.util.ArrayList;
import java.util.List;

/**
 * Tartine: a request for a network with particular transports and
 * capabilities. Ported per-field from
 * aosp-frameworks-base/core/java/android/net/NetworkRequest.java (AOSP): the
 * builder records the requested transports/capabilities and {@link
 * Builder#build} snapshots them, so a guest observes exactly what it asked
 * for. The shell has one always-connected network, so the request is not
 * matched against anything yet.
 */
public class NetworkRequest {

    private final int[] mTransportTypes;
    private final int[] mCapabilities;
    private final boolean mIncludeOtherUidNetworks;

    NetworkRequest(int[] transportTypes, int[] capabilities,
            boolean includeOtherUidNetworks) {
        mTransportTypes = transportTypes;
        mCapabilities = capabilities;
        mIncludeOtherUidNetworks = includeOtherUidNetworks;
    }

    /** AOSP NetworkRequest.getTransportTypes. */
    public int[] getTransportTypes() {
        return mTransportTypes;
    }

    /** AOSP NetworkRequest.hasTransport. */
    public boolean hasTransport(int arg0) {
        for (int transport : mTransportTypes) {
            if (transport == arg0) {
                return true;
            }
        }
        return false;
    }

    /** AOSP NetworkRequest.getCapabilities. */
    public int[] getCapabilities() {
        return mCapabilities;
    }

    /** AOSP NetworkRequest.hasCapability. */
    public boolean hasCapability(int arg0) {
        for (int capability : mCapabilities) {
            if (capability == arg0) {
                return true;
            }
        }
        return false;
    }

    /** AOSP NetworkRequest.isIncludeOtherUidNetworks. */
    public boolean isIncludeOtherUidNetworks() {
        return mIncludeOtherUidNetworks;
    }

    /** AOSP NetworkRequest.Builder: fluent request builder. */
    public static class Builder {

        private final List<Integer> mTransportTypes = new ArrayList<>();
        private final List<Integer> mCapabilities = new ArrayList<>();
        private boolean mIncludeOtherUidNetworks;

        /** AOSP NetworkRequest.Builder(). */
        public Builder() {
        }

        /** AOSP Builder.addTransportType. */
        public Builder addTransportType(int arg0) {
            mTransportTypes.add(arg0);
            return this;
        }

        /** AOSP Builder.removeTransportType. */
        public Builder removeTransportType(int arg0) {
            mTransportTypes.remove(Integer.valueOf(arg0));
            return this;
        }

        /** AOSP Builder.addCapability. */
        public Builder addCapability(int arg0) {
            mCapabilities.add(arg0);
            return this;
        }

        /** AOSP Builder.removeCapability. */
        public Builder removeCapability(int arg0) {
            mCapabilities.remove(Integer.valueOf(arg0));
            return this;
        }

        /** AOSP Builder.setIncludeOtherUidNetworks. */
        public Builder setIncludeOtherUidNetworks(boolean arg0) {
            mIncludeOtherUidNetworks = arg0;
            return this;
        }

        /** AOSP Builder.build. */
        public NetworkRequest build() {
            return new NetworkRequest(toArray(mTransportTypes),
                    toArray(mCapabilities), mIncludeOtherUidNetworks);
        }

        private static int[] toArray(List<Integer> values) {
            int[] out = new int[values.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = values.get(i);
            }
            return out;
        }
    }
}
