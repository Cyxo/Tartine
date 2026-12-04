package android.database.sqlite;

import android.database.SQLException;

/** AOSP SQLiteException: an SQLite-specific runtime error. */
public class SQLiteException extends SQLException {

    public SQLiteException() {
        super();
    }

    public SQLiteException(String message) {
        super(message);
    }

    public SQLiteException(String message, Throwable cause) {
        super(message, cause);
    }

    public SQLiteException(Throwable cause) {
        super(cause);
    }
}
