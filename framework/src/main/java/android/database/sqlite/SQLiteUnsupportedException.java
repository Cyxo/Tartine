package android.database.sqlite;

/**
 * AOSP SQLiteUnsupportedException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteUnsupportedException extends SQLiteException {

    public SQLiteUnsupportedException() {
        super();
    }

    public SQLiteUnsupportedException(String arg0) {
        super(arg0);
    }

    public SQLiteUnsupportedException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteUnsupportedException(Throwable arg0) {
        super(arg0);
    }
}
