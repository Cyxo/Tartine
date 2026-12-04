package android.database.sqlite;

/**
 * AOSP SQLiteDatatypeMismatchException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteDatatypeMismatchException extends SQLiteException {

    public SQLiteDatatypeMismatchException() {
        super();
    }

    public SQLiteDatatypeMismatchException(String arg0) {
        super(arg0);
    }

    public SQLiteDatatypeMismatchException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteDatatypeMismatchException(Throwable arg0) {
        super(arg0);
    }
}
