package android.database.sqlite;

/**
 * AOSP SQLiteReadOnlyDatabaseException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteReadOnlyDatabaseException extends SQLiteException {

    public SQLiteReadOnlyDatabaseException() {
        super();
    }

    public SQLiteReadOnlyDatabaseException(String arg0) {
        super(arg0);
    }

    public SQLiteReadOnlyDatabaseException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteReadOnlyDatabaseException(Throwable arg0) {
        super(arg0);
    }
}
