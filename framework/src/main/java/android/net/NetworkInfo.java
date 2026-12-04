package android.net;

/** AOSP NetworkInfo: the state of one network interface. */
public class NetworkInfo {

    /** AOSP NetworkInfo.State. */
    public enum State {
        CONNECTING, CONNECTED, SUSPENDED, DISCONNECTING, DISCONNECTED, UNKNOWN
    }

    private final int type;
    private final State state;

    public NetworkInfo(int networkType, State networkState) {
        this.type = networkType;
        this.state = networkState;
    }

    /** AOSP NetworkInfo.getType: ConnectivityManager.TYPE_* value. */
    public int getType() {
        return type;
    }

    /** AOSP NetworkInfo.getTypeName: the uppercase transport name. */
    public String getTypeName() {
        return type == ConnectivityManager.TYPE_WIFI ? "WIFI" : "MOBILE";
    }

    public State getState() {
        return state;
    }

    public boolean isConnected() {
        return state == State.CONNECTED;
    }

    public boolean isConnectedOrConnecting() {
        return state == State.CONNECTED || state == State.CONNECTING;
    }

    /** AOSP NetworkInfo.isAvailable: a connected network is usable. */
    public boolean isAvailable() {
        return isConnected();
    }
}
