package android.os;

/** AOSP exception for a cancelled asynchronous operation. */
public class OperationCanceledException extends RuntimeException {
    public OperationCanceledException() {
        super();
    }

    public OperationCanceledException(String message) {
        super(message);
    }

    public OperationCanceledException(String message, Throwable cause) {
        super(message, cause);
    }
}
