package android.database.sqlite;

/**
 * AOSP SQLiteAccessPermException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteAccessPermException extends SQLiteException {

    public SQLiteAccessPermException() {
        super();
    }

    public SQLiteAccessPermException(String arg0) {
        super(arg0);
    }

    public SQLiteAccessPermException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteAccessPermException(Throwable arg0) {
        super(arg0);
    }
}
