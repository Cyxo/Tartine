package android.database.sqlite;

/**
 * AOSP SQLiteDatabaseCorruptException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteDatabaseCorruptException extends SQLiteException {

    public SQLiteDatabaseCorruptException() {
        super();
    }

    public SQLiteDatabaseCorruptException(String arg0) {
        super(arg0);
    }

    public SQLiteDatabaseCorruptException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteDatabaseCorruptException(Throwable arg0) {
        super(arg0);
    }
}
