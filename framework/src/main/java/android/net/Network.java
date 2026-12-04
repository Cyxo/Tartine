package android.net;

/** AOSP Network: an opaque handle for one connected network. */
public class Network {

    private final int netId;

    public Network(int networkId) {
        this.netId = networkId;
    }

    /** AOSP Network.getNetId: the handle's identifier. */
    public int getNetId() {
        return netId;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Network && ((Network) other).netId == netId;
    }

    @Override
    public int hashCode() {
        return netId;
    }

    @Override
    public String toString() {
        return Integer.toString(netId);
    }
}
