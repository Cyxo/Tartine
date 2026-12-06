package android.database.sqlite;

import java.util.ArrayList;
import java.util.List;

/**
 * AOSP SQLiteProgram: a SQL string plus its positional bind arguments.
 * Bind slots are 1-based, exactly like the native statement the platform
 * wraps; the values are handed to the host SQLite driver at execution time.
 */
    public class SQLiteProgram extends SQLiteClosable {

    final SQLiteDatabase database;
    final String sql;
    final List<Object> bindArgs = new ArrayList<>();

    SQLiteProgram(SQLiteDatabase database, String sql) {
        this.database = database;
        this.sql = sql;
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public SQLiteProgram() {
        this(null, null);
    }

    public void bindAllArgsAsStrings(String[] arg0) {
        if (arg0 == null) {
            return;
        }
        for (int i = 0; i < arg0.length; i++) {
            bindString(i + 1, arg0[i]);
        }
    }

    public void bindBlob(int arg0, byte[] arg1) {
        setArg(arg0, arg1);
    }

    public void bindDouble(int arg0, double arg1) {
        setArg(arg0, arg1);
    }

    public void bindLong(int arg0, long arg1) {
        setArg(arg0, arg1);
    }

    public void bindNull(int arg0) {
        setArg(arg0, null);
    }

    public void bindString(int arg0, String arg1) {
        setArg(arg0, arg1);
    }

    public void clearBindings() {
        bindArgs.clear();
    }

    public final int getUniqueId() {
        return System.identityHashCode(this);
    }

    private void setArg(int index, Object value) {
        if (index < 1) {
            throw new SQLiteBindOrColumnIndexOutOfRangeException(
                    "bind index must be >= 1: " + index);
        }
        while (bindArgs.size() < index) {
            bindArgs.add(null);
        }
        bindArgs.set(index - 1, value);
    }

    /** Positional arguments as the JDBC binder expects them. */
    Object[] args() {
        return bindArgs.toArray();
    }
    }
