package android.os;

/** AOSP AndroidException: base runtime exception for Android OS failures. */
public class AndroidException extends RuntimeException {
    public AndroidException() {
        super();
    }

    public AndroidException(String message) {
        super(message);
    }

    public AndroidException(String message, Throwable cause) {
        super(message, cause);
    }

    public AndroidException(Throwable cause) {
        super(cause);
    }
}
