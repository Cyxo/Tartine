package android.os;

/** AOSP BadParcelableException: malformed data encountered while unmarshalling. */
public class BadParcelableException extends AndroidException {
    public BadParcelableException() {
        super();
    }

    public BadParcelableException(String message) {
        super(message);
    }

    public BadParcelableException(String message, Throwable cause) {
        super(message, cause);
    }

    public BadParcelableException(Throwable cause) {
        super(cause);
    }
}
