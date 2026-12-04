package android.database.sqlite;

/**
 * AOSP SQLiteCantOpenDatabaseException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteCantOpenDatabaseException extends SQLiteException {

    public SQLiteCantOpenDatabaseException() {
        super();
    }

    public SQLiteCantOpenDatabaseException(String arg0) {
        super(arg0);
    }

    public SQLiteCantOpenDatabaseException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteCantOpenDatabaseException(Throwable arg0) {
        super(arg0);
    }
}
