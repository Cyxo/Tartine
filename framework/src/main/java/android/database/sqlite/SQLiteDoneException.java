package android.database.sqlite;

/**
 * AOSP SQLiteDoneException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteDoneException extends SQLiteException {

    public SQLiteDoneException() {
        super();
    }

    public SQLiteDoneException(String arg0) {
        super(arg0);
    }

    public SQLiteDoneException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteDoneException(Throwable arg0) {
        super(arg0);
    }
}
