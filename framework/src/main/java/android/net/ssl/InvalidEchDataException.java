package android.net.ssl;

import javax.net.ssl.SSLException;

/**
 * Exception thrown when the ECH (Encrypted Client Hello) data is empty or
 * invalid.
 *
 * <p>Added in API level 37 (Android 16 QPR). Tartine models API 36, but apps
 * built against the newer SDK reference the type (OkHttp's platform probe
 * names it in a catch clause), so the framework carries the forward-compatible
 * class. The host JVM's TLS stack never throws it; it exists for linkage.
 */
public class InvalidEchDataException extends SSLException {

    private static final long serialVersionUID = 1L;

    /** AOSP InvalidEchDataException(String message). */
    public InvalidEchDataException(String message) {
        super(message);
    }
}
