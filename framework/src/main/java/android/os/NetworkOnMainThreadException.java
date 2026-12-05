package android.os;

/** AOSP exception thrown when StrictMode detects networking on the main thread. */
public class NetworkOnMainThreadException extends RuntimeException {
    public NetworkOnMainThreadException() {
        super();
    }

    public NetworkOnMainThreadException(String message) {
        super(message);
    }
}
