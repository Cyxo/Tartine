package android.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The desktop's single connected WiFi network model. */
class ConnectivityManagerTest {
    @Test
    void wifiNetworkInfoAnswersTheActiveConnection() {
        ConnectivityManager manager = new ConnectivityManager();

        NetworkInfo wifi = manager.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
        assertEquals(ConnectivityManager.TYPE_WIFI, wifi.getType());
        assertEquals(NetworkInfo.State.CONNECTED, wifi.getState());
        assertTrue(wifi.isConnected());
        assertTrue(wifi.isAvailable());
        assertEquals("WIFI", wifi.getTypeName());
        assertEquals(wifi.getType(), manager.getActiveNetworkInfo().getType());
        assertNull(manager.getNetworkInfo(ConnectivityManager.TYPE_MOBILE));
    }
}
