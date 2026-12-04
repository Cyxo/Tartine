package android.database.sqlite;

/**
 * AOSP SQLiteMisuseException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteMisuseException extends SQLiteException {

    public SQLiteMisuseException() {
        super();
    }

    public SQLiteMisuseException(String arg0) {
        super(arg0);
    }

    public SQLiteMisuseException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteMisuseException(Throwable arg0) {
        super(arg0);
    }
}
