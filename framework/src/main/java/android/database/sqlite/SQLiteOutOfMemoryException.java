package android.database.sqlite;

/**
 * AOSP SQLiteOutOfMemoryException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteOutOfMemoryException extends SQLiteException {

    public SQLiteOutOfMemoryException() {
        super();
    }

    public SQLiteOutOfMemoryException(String arg0) {
        super(arg0);
    }

    public SQLiteOutOfMemoryException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteOutOfMemoryException(Throwable arg0) {
        super(arg0);
    }
}
