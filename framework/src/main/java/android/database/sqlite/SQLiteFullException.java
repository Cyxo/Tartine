package android.database.sqlite;

/**
 * AOSP SQLiteFullException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteFullException extends SQLiteException {

    public SQLiteFullException() {
        super();
    }

    public SQLiteFullException(String arg0) {
        super(arg0);
    }

    public SQLiteFullException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteFullException(Throwable arg0) {
        super(arg0);
    }
}
