package android.net;

/**
 * AOSP ConnectivityManager for a desktop host: one always-connected,
 * unmetered WiFi network. Callback registration is inert (the host has no
 * Android network watcher), which is exactly how a stable connection looks
 * to WorkManager's NetworkStateTracker.
 */
public class ConnectivityManager {

    public static final int TYPE_MOBILE = 0;
    public static final int TYPE_WIFI = 1;

    /** AOSP NetworkCallback: default no-op notifications. */
    public static class NetworkCallback {
        public void onAvailable(Network network) {
        }

        public void onLost(Network network) {
        }

        public void onCapabilitiesChanged(Network network,
                NetworkCapabilities capabilities) {
        }

        public void onLinkPropertiesChanged(Network network,
                LinkProperties linkProperties) {
        }
    }

    public ConnectivityManager() {
    }

    /** The desktop's connected WiFi NetworkInfo. */
    public NetworkInfo getActiveNetworkInfo() {
        return new NetworkInfo(TYPE_WIFI, NetworkInfo.State.CONNECTED);
    }

    /** AOSP getNetworkInfo: the desktop exposes only its WiFi connection. */
    public NetworkInfo getNetworkInfo(int type) {
        return type == TYPE_WIFI ? getActiveNetworkInfo() : null;
    }

    /** AOSP getActiveNetwork: the handle for that same connection. */
    public Network getActiveNetwork() {
        return new Network(1);
    }

    /** AOSP getNetworkCapabilities: unmetered internet over WiFi. */
    public NetworkCapabilities getNetworkCapabilities(Network network) {
        return new NetworkCapabilities();
    }

    /** AOSP isActiveNetworkMetered: a desktop connection is unmetered. */
    public boolean isActiveNetworkMetered() {
        return false;
    }

    /** Registration is inert: the desktop connection never changes. */
    public void registerDefaultNetworkCallback(NetworkCallback callback) {
    }

    /** AOSP unregisterNetworkCallback: inert removal. */
    public void unregisterNetworkCallback(NetworkCallback callback) {
    }
}
