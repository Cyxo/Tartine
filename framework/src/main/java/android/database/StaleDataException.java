package android.database;

/**
 * AOSP StaleDataException: an operation touched a cursor whose data was
 * invalidated by a requery.
 */
public class StaleDataException extends RuntimeException {

    public StaleDataException() {
        super();
    }

    public StaleDataException(String arg0) {
        super(arg0);
    }
}
