package android.database.sqlite;

/**
 * AOSP SQLiteBlobTooBigException: a specific SQLite runtime error. The shell's database layer
 * raises the AOSP exception type for each failure, so guests catch the same
 * class they would on a device.
 */
public class SQLiteBlobTooBigException extends SQLiteException {

    public SQLiteBlobTooBigException() {
        super();
    }

    public SQLiteBlobTooBigException(String arg0) {
        super(arg0);
    }

    public SQLiteBlobTooBigException(String arg0, Throwable arg1) {
        super(arg0, arg1);
    }

    public SQLiteBlobTooBigException(Throwable arg0) {
        super(arg0);
    }
}
