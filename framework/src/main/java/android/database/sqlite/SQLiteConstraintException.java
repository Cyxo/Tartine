package android.database.sqlite;

/**
 * AOSP SQLiteConstraintException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteConstraintException extends SQLiteException {

    public SQLiteConstraintException() {
        super();
    }

    public SQLiteConstraintException(String arg0) {
        super(arg0);
    }

    public SQLiteConstraintException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteConstraintException(Throwable arg0) {
        super(arg0);
    }
}
