package android.database.sqlite;

/**
 * AOSP SQLiteToomanyException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteToomanyException extends SQLiteException {

    public SQLiteToomanyException() {
        super();
    }

    public SQLiteToomanyException(String arg0) {
        super(arg0);
    }

    public SQLiteToomanyException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteToomanyException(Throwable arg0) {
        super(arg0);
    }
}
