package android.database.sqlite;

/**
 * AOSP SQLiteBindOrColumnIndexOutOfRangeException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteBindOrColumnIndexOutOfRangeException extends SQLiteException {

    public SQLiteBindOrColumnIndexOutOfRangeException() {
        super();
    }

    public SQLiteBindOrColumnIndexOutOfRangeException(String arg0) {
        super(arg0);
    }

    public SQLiteBindOrColumnIndexOutOfRangeException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteBindOrColumnIndexOutOfRangeException(Throwable arg0) {
        super(arg0);
    }
}
