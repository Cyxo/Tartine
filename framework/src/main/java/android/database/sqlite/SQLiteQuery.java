package android.database.sqlite;

/**
 * AOSP SQLiteQuery: the query form of a program. Guest cursor factories
 * (Room's FrameworkSQLiteDatabase) bind their selection arguments onto this
 * object before the cursor reads the rows.
 */
    public class SQLiteQuery extends SQLiteProgram {

    SQLiteQuery(SQLiteDatabase database, String sql) {
        super(database, sql);
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public SQLiteQuery() {
    }

    public String toString() {
        return "SQLiteQuery{" + sql + "}";
    }
    }
