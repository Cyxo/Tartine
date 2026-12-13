package android.location;

import android.os.Bundle;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;

/**
 * Tartine: the location service facade. The desktop has no GPS provider;
 * provider selection still answers names and location reads answer null, so
 * analytics and optional location consumers follow their no-fix paths.
 */
public class LocationManager {

    public static final String GPS_PROVIDER = "gps";
    public static final String NETWORK_PROVIDER = "network";
    public static final String PASSIVE_PROVIDER = "passive";
    public static final String FUSED_PROVIDER = "fused";

    public static final String KEY_LOCATION_CHANGED =
            "location";
    public static final String KEY_PROVIDER_ENABLED =
            "provider-enabled";
    public static final String KEY_PROVIDER_DISABLED =
            "provider-disabled";
    public static final String KEY_STATUS_CHANGED =
            "status";

    public LocationManager() {
    }

    public String getBestProvider(Criteria criteria, boolean enabledOnly) {
        return GPS_PROVIDER;
    }

    public Location getLastKnownLocation(String provider) {
        return null;
    }

    public boolean isProviderEnabled(String provider) {
        return false;
    }

    public List<String> getAllProviders() {
        List<String> providers = new ArrayList<>();
        providers.add(GPS_PROVIDER);
        providers.add(NETWORK_PROVIDER);
        return providers;
    }

    public List<String> getProviders(boolean enabledOnly) {
        return getAllProviders();
    }

    public List<String> getProviders(Criteria criteria, boolean enabledOnly) {
        return getAllProviders();
    }

    public void requestLocationUpdates(String provider, long minTime,
            float minDistance, LocationListener listener) {
    }

    public void requestLocationUpdates(String provider, long minTime,
            float minDistance, LocationListener listener, Looper looper) {
    }

    public void requestSingleUpdate(String provider, LocationListener listener,
            Looper looper) {
    }

    public void requestSingleUpdate(Criteria criteria, LocationListener listener,
            Looper looper) {
    }

    public void removeUpdates(LocationListener listener) {
    }

    public void removeUpdates(android.app.PendingIntent intent) {
    }

    public boolean sendExtraCommand(String provider, String command,
            Bundle extras) {
        return false;
    }
}
