package android.database.sqlite;

/**
 * AOSP SQLiteDatabaseLockedException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteDatabaseLockedException extends SQLiteException {

    public SQLiteDatabaseLockedException() {
        super();
    }

    public SQLiteDatabaseLockedException(String arg0) {
        super(arg0);
    }

    public SQLiteDatabaseLockedException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteDatabaseLockedException(Throwable arg0) {
        super(arg0);
    }
}
