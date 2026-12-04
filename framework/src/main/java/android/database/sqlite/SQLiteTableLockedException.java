package android.database.sqlite;

/**
 * AOSP SQLiteTableLockedException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteTableLockedException extends SQLiteException {

    public SQLiteTableLockedException() {
        super();
    }

    public SQLiteTableLockedException(String arg0) {
        super(arg0);
    }

    public SQLiteTableLockedException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteTableLockedException(Throwable arg0) {
        super(arg0);
    }
}
