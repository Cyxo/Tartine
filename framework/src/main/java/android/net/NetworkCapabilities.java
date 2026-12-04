package android.net;

/**
 * AOSP NetworkCapabilities for the desktop's single unmetered internet
 * connection: internet-capable, unrestricted, WiFi transport.
 */
public class NetworkCapabilities {

    public static final int NET_CAPABILITY_INTERNET = 12;
    public static final int NET_CAPABILITY_NOT_RESTRICTED = 13;
    public static final int NET_CAPABILITY_NOT_METERED = 11;
    public static final int TRANSPORT_WIFI = 1;
    public static final int TRANSPORT_CELLULAR = 0;

    /** AOSP hasTransport: the desktop's connection is WiFi. */
    public boolean hasTransport(int transportType) {
        return transportType == TRANSPORT_WIFI;
    }

    /** AOSP hasCapability: internet, unrestricted and unmetered. */
    public boolean hasCapability(int capability) {
        return capability == NET_CAPABILITY_INTERNET
                || capability == NET_CAPABILITY_NOT_RESTRICTED
                || capability == NET_CAPABILITY_NOT_METERED;
    }

    /** AOSP isMetered: a desktop connection is not metered. */
    public boolean isMetered() {
        return false;
    }
}
