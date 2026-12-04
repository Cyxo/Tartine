package android.os;

/**
 * AOSP {@code android.os.DeadObjectException}: the peer of a binder call has
 * died. The shell has no binder IPC, but GMS declares the catch type, so the
 * exception keeps the platform shape.
 */
public class DeadObjectException extends RuntimeException {
    public DeadObjectException() {
    }

    public DeadObjectException(String message) {
        super(message);
    }

    public DeadObjectException(String message, Throwable cause) {
        super(message, cause);
    }

    public DeadObjectException(Throwable cause) {
        super(cause);
    }
}
