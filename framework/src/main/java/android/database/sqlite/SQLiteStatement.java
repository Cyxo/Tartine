package android.database.sqlite;

import android.database.Cursor;
import android.os.ParcelFileDescriptor;

/**
 * AOSP SQLiteStatement: executes one compiled statement. Execution goes to
 * the same host SQLite connection as the owning database, so transactions
 * and constraint failures behave like the platform's.
 */
    public class SQLiteStatement extends SQLiteProgram {

    SQLiteStatement(SQLiteDatabase database, String sql) {
        super(database, sql);
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public SQLiteStatement() {
    }

    public void execute() {
        database.executeSql(sql, args());
    }

    public long executeInsert() {
        return database.executeInsert(sql, args());
    }

    public int executeUpdateDelete() {
        return database.executeUpdateDelete(sql, args());
    }

    public ParcelFileDescriptor simpleQueryForBlobFileDescriptor() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/database/sqlite/SQLiteStatement;->simpleQueryForBlobFileDescriptor()Landroid/os/ParcelFileDescriptor;");
    }

    public long simpleQueryForLong() {
        try (Cursor cursor = database.rawQuery(sql, args())) {
            if (!cursor.moveToFirst()) {
                throw new SQLiteDoneException(
                        "no row for a single-value query");
            }
            return cursor.getLong(0);
        }
    }

    public String simpleQueryForString() {
        try (Cursor cursor = database.rawQuery(sql, args())) {
            if (!cursor.moveToFirst()) {
                throw new SQLiteDoneException(
                        "no row for a single-value query");
            }
            return cursor.getString(0);
        }
    }

    public String toString() {
        return "SQLiteStatement{" + sql + "}";
    }
    }
