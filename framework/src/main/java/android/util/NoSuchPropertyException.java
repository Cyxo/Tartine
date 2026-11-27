package android.util;

/**
 * AOSP {@code android.util.NoSuchPropertyException}: thrown when
 * {@link Property#of} cannot resolve the requested accessor.
 */
public class NoSuchPropertyException extends RuntimeException {

    public NoSuchPropertyException(String s) {
        super(s);
    }
}
