package android.database.sqlite;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseErrorHandler;
import android.os.CancellationSignal;
import android.util.Pair;
import java.io.File;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;
import tartine.fw.AppFiles;
import tartine.fw.JdbcSQLite;

/**
 * AOSP SQLiteDatabase backed by the host's real SQLite engine (Xerial JDBC).
 *
 * <p>The desktop shell has no guest native SQLite, so the framework maps this
 * API onto a genuine SQLite connection: SQL parsing, constraints, rowids,
 * type affinity and transactions all come from the same engine Android uses.
 * Queries materialize their rows into {@link SQLiteCursor} (the platform's
 * CursorWindow equivalent) and write operations run on one connection, which
 * is what makes {@code beginTransaction}/{@code setTransactionSuccessful}/
 * {@code endTransaction} and {@code getWritableDatabase} sharing correct.
 */
    public class SQLiteDatabase extends SQLiteClosable {

    public static final int CONFLICT_ABORT = 2;
    public static final int CONFLICT_FAIL = 3;
    public static final int CONFLICT_IGNORE = 4;
    public static final int CONFLICT_NONE = 0;
    public static final int CONFLICT_REPLACE = 5;
    public static final int CONFLICT_ROLLBACK = 1;
    public static final int CREATE_IF_NECESSARY = 268435456;
    public static final int ENABLE_WRITE_AHEAD_LOGGING = 536870912;
    public static final String JOURNAL_MODE_DELETE = "DELETE";
    public static final String JOURNAL_MODE_MEMORY = "MEMORY";
    public static final String JOURNAL_MODE_OFF = "OFF";
    public static final String JOURNAL_MODE_PERSIST = "PERSIST";
    public static final String JOURNAL_MODE_TRUNCATE = "TRUNCATE";
    public static final String JOURNAL_MODE_WAL = "WAL";
    public static final int MAX_SQL_CACHE_SIZE = 100;
    public static final int NO_LOCALIZED_COLLATORS = 16;
    public static final int OPEN_READONLY = 1;
    public static final int OPEN_READWRITE = 0;
    public static final int SQLITE_MAX_LIKE_PATTERN_LENGTH = 50000;
    public static final String SYNC_MODE_EXTRA = "EXTRA";
    public static final String SYNC_MODE_FULL = "FULL";
    public static final String SYNC_MODE_NORMAL = "NORMAL";
    public static final String SYNC_MODE_OFF = "OFF";

    private final Object connectionLock = new Object();
    private Connection connection;
    private String path;
    private boolean readOnly;
    private TransactionFrame transactionStack;
    private Thread transactionThread;

    /**
     * AOSP {@code SQLiteSession.Transaction}: one nesting level. Android
     * allows nested transactions on the same thread - only the outermost one
     * talks to SQLite, and a nested frame that ends without being marked
     * successful fails its parent ({@code mChildFailed}).
     */
    private static final class TransactionFrame {
        final TransactionFrame parent;
        final SQLiteTransactionListener listener;
        boolean markedSuccessful;
        boolean childFailed;

        TransactionFrame(TransactionFrame parent,
                SQLiteTransactionListener listener) {
            this.parent = parent;
            this.listener = listener;
        }
    }

    private SQLiteDatabase() {
    }

    public void beginTransaction() {
        beginTransactionWithListener(null);
    }

    public void beginTransactionNonExclusive() {
        beginTransactionWithListener(null);
    }

    public void beginTransactionReadOnly() {
        beginTransactionWithListener(null);
    }

    /**
     * AOSP {@code SQLiteSession.beginTransaction}: nested begins are legal.
     * Only the outermost frame switches the connection out of auto-commit;
     * inner frames share it, exactly like SQLite's single BEGIN with the
     * session's own frame stack on top. Room nests transactions through its
     * {@code withTransaction} blocks, so rejecting the inner begin aborts
     * otherwise valid writes.
     */
    public void beginTransactionWithListener(SQLiteTransactionListener arg0) {
        synchronized (connectionLock) {
            if (transactionStack == null) {
                try {
                    connection.setAutoCommit(false);
                } catch (SQLException e) {
                    throw mapException(e, "BEGIN");
                }
                transactionThread = Thread.currentThread();
            }
            transactionStack = new TransactionFrame(transactionStack, arg0);
        }
        if (arg0 != null) {
            arg0.onBegin();
        }
    }

    public void beginTransactionWithListenerNonExclusive(SQLiteTransactionListener arg0) {
        beginTransactionWithListener(arg0);
    }

    public void beginTransactionWithListenerReadOnly(SQLiteTransactionListener arg0) {
        beginTransactionWithListener(arg0);
    }

    public SQLiteStatement compileStatement(String arg0) {
        return new SQLiteStatement(this, arg0);
    }

    public static SQLiteDatabase create(SQLiteDatabase.CursorFactory arg0) {
        return open(":memory:", 0);
    }

    public static SQLiteDatabase createInMemory(SQLiteDatabase.OpenParams arg0) {
        return open(":memory:", 0);
    }

    public SQLiteRawStatement createRawStatement(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/database/sqlite/SQLiteDatabase;->createRawStatement(Ljava/lang/String;)Landroid/database/sqlite/SQLiteRawStatement;");
    }

    public int delete(String arg0, String arg1, String[] arg2) {
        String sql = "DELETE FROM " + arg0
                + (arg1 == null || arg1.isEmpty() ? "" : " WHERE " + arg1);
        return executeUpdateDelete(sql, arg2);
    }

    public static boolean deleteDatabase(File arg0) {
        java.nio.file.Path host = hostPath(arg0.getPath());
        if (host == null) {
            return false;
        }
        boolean deleted = true;
        for (String suffix : new String[] {"", "-journal", "-wal", "-shm"}) {
            try {
                Files.deleteIfExists(java.nio.file.Path.of(
                        host.toString() + suffix));
            } catch (java.io.IOException e) {
                deleted = false;
            }
        }
        return deleted;
    }

    public void disableWriteAheadLogging() {
        executeSql("PRAGMA journal_mode = DELETE", null);
    }

    public boolean enableWriteAheadLogging() {
        executeSql("PRAGMA journal_mode = WAL", null);
        return true;
    }

    /**
     * AOSP {@code SQLiteSession.endTransaction}: pop one frame. The JDBC
     * commit/rollback happens only when the outermost frame closes, and only
     * when it was marked successful with no failed child; an unsuccessful
     * nested frame poisons its parent instead of touching the connection.
     */
    public void endTransaction() {
        final SQLiteTransactionListener listener;
        final boolean commit;
        synchronized (connectionLock) {
            TransactionFrame frame = transactionStack;
            if (frame == null) {
                throw new IllegalStateException(
                        "Cannot end a transaction when none is active");
            }
            listener = frame.listener;
            commit = frame.markedSuccessful && !frame.childFailed;
            try {
                if (frame.parent == null) {
                    if (commit) {
                        connection.commit();
                    } else {
                        connection.rollback();
                    }
                    connection.setAutoCommit(true);
                }
            } catch (SQLException e) {
                throw mapException(e, commit ? "COMMIT" : "ROLLBACK");
            } finally {
                transactionStack = frame.parent;
                if (frame.parent != null) {
                    if (!commit) {
                        frame.parent.childFailed = true;
                    }
                } else {
                    transactionThread = null;
                }
            }
        }
        if (listener != null) {
            if (commit) {
                listener.onCommit();
            } else {
                listener.onRollback();
            }
        }
    }

    public void execPerConnectionSQL(String arg0, Object[] arg1) {
        executeSql(arg0, arg1);
    }

    public void execSQL(String arg0) {
        executeSql(arg0, null);
    }

    public void execSQL(String arg0, Object[] arg1) {
        executeSql(arg0, arg1);
    }

    protected void finalize() {
        // AOSP warns about leaked databases; closing here is the safe twin.
        onAllReferencesReleased();
    }

    public static String findEditTable(String arg0) {
        if (arg0 == null) {
            return null;
        }
        String sql = arg0.trim();
        String upper = sql.toUpperCase(Locale.ROOT);
        String[] markers = {"INSERT INTO ", "REPLACE INTO ", "UPDATE ",
                "DELETE FROM "};
        for (String marker : markers) {
            if (upper.startsWith(marker)) {
                String rest = sql.substring(marker.length()).trim();
                int end = 0;
                while (end < rest.length()
                        && !Character.isWhitespace(rest.charAt(end))
                        && rest.charAt(end) != '(') {
                    end++;
                }
                return rest.substring(0, end);
            }
        }
        return null;
    }

    public List<Pair<String, String>> getAttachedDbs() {
        try (Cursor cursor = rawQuery("PRAGMA database_list", (Object[]) null)) {
            List<Pair<String, String>> result = new ArrayList<>();
            while (cursor.moveToNext()) {
                result.add(Pair.create(cursor.getString(1),
                        cursor.getString(2)));
            }
            return result;
        }
    }

    public long getLastChangedRowCount() {
        return queryLong("SELECT changes()");
    }

    public long getLastInsertRowId() {
        return queryLong("SELECT last_insert_rowid()");
    }

    public long getMaximumSize() {
        return queryLong("PRAGMA max_page_count") * getPageSize();
    }

    public long getPageSize() {
        return queryLong("PRAGMA page_size");
    }

    public String getPath() {
        return path;
    }

    public Map<String, String> getSyncedTables() {
        return Collections.emptyMap();
    }

    public long getTotalChangedRowCount() {
        return queryLong("SELECT total_changes()");
    }

    public int getVersion() {
        return (int) queryLong("PRAGMA user_version");
    }

    public boolean inTransaction() {
        return transactionStack != null;
    }

    public long insert(String arg0, String arg1, ContentValues arg2) {
        return insertWithOnConflict(arg0, arg1, arg2, CONFLICT_NONE);
    }

    public long insertOrThrow(String arg0, String arg1, ContentValues arg2) {
        return insertWithOnConflict(arg0, arg1, arg2, CONFLICT_NONE);
    }

    public long insertWithOnConflict(String arg0, String arg1, ContentValues arg2, int arg3) {
        StringBuilder sql = new StringBuilder("INSERT");
        sql.append(conflictClause(arg3));
        sql.append(" INTO ").append(arg0);
        List<Object> args = new ArrayList<>();
        if (arg2 == null || arg2.isEmpty()) {
            sql.append('(').append(arg1).append(") VALUES(NULL)");
        } else {
            StringBuilder columns = new StringBuilder("(");
            StringBuilder placeholders = new StringBuilder("(");
            for (Map.Entry<String, Object> entry : arg2.valueSet()) {
                if (columns.length() > 1) {
                    columns.append(',');
                    placeholders.append(',');
                }
                columns.append(entry.getKey());
                placeholders.append('?');
                args.add(entry.getValue());
            }
            sql.append(columns).append(") VALUES").append(placeholders)
                    .append(')');
        }
        return executeInsert(sql.toString(), args.toArray());
    }

    public boolean isDatabaseIntegrityOk() {
        try (Cursor cursor = rawQuery("PRAGMA integrity_check",
                (Object[]) null)) {
            return cursor.moveToFirst()
                    && "ok".equalsIgnoreCase(cursor.getString(0));
        }
    }

    public boolean isDbLockedByCurrentThread() {
        return transactionStack != null
                && transactionThread == Thread.currentThread();
    }

    public boolean isDbLockedByOtherThreads() {
        return transactionStack != null
                && transactionThread != Thread.currentThread();
    }

    public boolean isOpen() {
        synchronized (connectionLock) {
            if (connection == null) {
                return false;
            }
            try {
                return !connection.isClosed();
            } catch (SQLException e) {
                return false;
            }
        }
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public boolean isWriteAheadLoggingEnabled() {
        try (Cursor cursor = rawQuery("PRAGMA journal_mode", (Object[]) null)) {
            return cursor.moveToFirst()
                    && JOURNAL_MODE_WAL.equalsIgnoreCase(cursor.getString(0));
        }
    }

    /** AOSP markTableSyncable: deprecated no-op on modern platforms. */
    public void markTableSyncable(String arg0, String arg1) {
    }

    public void markTableSyncable(String arg0, String arg1, String arg2) {
    }

    public boolean needUpgrade(int arg0) {
        return getVersion() < arg0;
    }

    protected void onAllReferencesReleased() {
        synchronized (connectionLock) {
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException e) {
                    // Closing is best effort, like the native finalizer.
                }
                connection = null;
            }
        }
    }

    public static SQLiteDatabase openDatabase(File arg0, SQLiteDatabase.OpenParams arg1) {
        SQLiteDatabase database = open(arg0.getPath(),
                arg1 == null ? 0 : arg1.getOpenFlags());
        if (arg1 != null && JOURNAL_MODE_WAL.equalsIgnoreCase(
                arg1.getJournalMode())) {
            database.enableWriteAheadLogging();
        }
        return database;
    }

    public static SQLiteDatabase openDatabase(String arg0, SQLiteDatabase.CursorFactory arg1, int arg2) {
        return open(arg0, arg2);
    }

    public static SQLiteDatabase openDatabase(String arg0, SQLiteDatabase.CursorFactory arg1, int arg2, DatabaseErrorHandler arg3) {
        return open(arg0, arg2);
    }

    public static SQLiteDatabase openOrCreateDatabase(File arg0, SQLiteDatabase.CursorFactory arg1) {
        return open(arg0.getPath(), 0);
    }

    public static SQLiteDatabase openOrCreateDatabase(String arg0, SQLiteDatabase.CursorFactory arg1) {
        return open(arg0, 0);
    }

    public static SQLiteDatabase openOrCreateDatabase(String arg0, SQLiteDatabase.CursorFactory arg1, DatabaseErrorHandler arg2) {
        return open(arg0, 0);
    }

    public Cursor query(boolean arg0, String arg1, String[] arg2, String arg3, String[] arg4, String arg5, String arg6, String arg7, String arg8) {
        return rawQuery(buildQuery(arg0, arg1, arg2, arg3, arg5, arg6, arg7,
                arg8), arg4);
    }

    public Cursor query(boolean arg0, String arg1, String[] arg2, String arg3, String[] arg4, String arg5, String arg6, String arg7, String arg8, CancellationSignal arg9) {
        return query(arg0, arg1, arg2, arg3, arg4, arg5, arg6, arg7, arg8);
    }

    public Cursor query(String arg0, String[] arg1, String arg2, String[] arg3, String arg4, String arg5, String arg6) {
        return query(false, arg0, arg1, arg2, arg3, arg4, arg5, arg6, null);
    }

    public Cursor query(String arg0, String[] arg1, String arg2, String[] arg3, String arg4, String arg5, String arg6, String arg7) {
        return query(false, arg0, arg1, arg2, arg3, arg4, arg5, arg6, arg7);
    }

    public Cursor queryWithFactory(SQLiteDatabase.CursorFactory arg0, boolean arg1, String arg2, String[] arg3, String arg4, String[] arg5, String arg6, String arg7, String arg8, String arg9) {
        return query(arg1, arg2, arg3, arg4, arg5, arg6, arg7, arg8, arg9);
    }

    public Cursor queryWithFactory(SQLiteDatabase.CursorFactory arg0, boolean arg1, String arg2, String[] arg3, String arg4, String[] arg5, String arg6, String arg7, String arg8, String arg9, CancellationSignal arg10) {
        return query(arg1, arg2, arg3, arg4, arg5, arg6, arg7, arg8, arg9);
    }

    public Cursor rawQuery(String arg0, String[] arg1) {
        return rawQuery(arg0, (Object[]) arg1);
    }

    public Cursor rawQuery(String arg0, String[] arg1, CancellationSignal arg2) {
        return rawQuery(arg0, (Object[]) arg1);
    }

    /** Query with already-typed bind values (statements, internal callers). */
    Cursor rawQuery(String arg0, Object[] arg1) {
        synchronized (connectionLock) {
            try (PreparedStatement statement =
                    connection.prepareStatement(arg0)) {
                JdbcSQLite.bind(statement, arg1);
                // PRAGMA assignments and other non-query statements are
                // legal through rawQuery (Room sets foreign keys this way):
                // execute() reports whether rows came back at all.
                statement.execute();
                try (ResultSet results = statement.getResultSet()) {
                    if (results == null) {
                        return new SQLiteCursor(new String[0],
                                new ArrayList<>());
                    }
                    ResultSetMetaData meta = results.getMetaData();
                    int count = meta.getColumnCount();
                    String[] names = new String[count];
                    for (int i = 0; i < count; i++) {
                        names[i] = meta.getColumnLabel(i + 1);
                    }
                    List<Object[]> rows = new ArrayList<>();
                    while (results.next()) {
                        Object[] row = new Object[count];
                        for (int i = 0; i < count; i++) {
                            row[i] = JdbcSQLite.value(results, i + 1);
                        }
                        rows.add(row);
                    }
                    return new SQLiteCursor(names, rows);
                }
            } catch (SQLException e) {
                throw mapException(e, arg0);
            }
        }
    }

    public Cursor rawQueryWithFactory(SQLiteDatabase.CursorFactory arg0, String arg1, String[] arg2, String arg3) {
        SQLiteQuery query = new SQLiteQuery(this, arg1);
        if (arg2 != null) {
            query.bindAllArgsAsStrings(arg2);
        }
        if (arg0 != null) {
            // The factory binds its own values onto the program (Room's
            // SupportSQLiteQuery) and builds the cursor from it.
            Cursor cursor = arg0.newCursor(this, null, arg3, query);
            if (cursor != null) {
                return cursor;
            }
        }
        return rawQuery(arg1, query.args());
    }

    public Cursor rawQueryWithFactory(SQLiteDatabase.CursorFactory arg0, String arg1, String[] arg2, String arg3, CancellationSignal arg4) {
        return rawQueryWithFactory(arg0, arg1, arg2, arg3);
    }

    public static int releaseMemory() {
        return 0;
    }

    public long replace(String arg0, String arg1, ContentValues arg2) {
        return insertWithOnConflict(arg0, arg1, arg2, CONFLICT_REPLACE);
    }

    public long replaceOrThrow(String arg0, String arg1, ContentValues arg2) {
        return insertWithOnConflict(arg0, arg1, arg2, CONFLICT_REPLACE);
    }

    public void setCustomAggregateFunction(String arg0, BinaryOperator<String> arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/database/sqlite/SQLiteDatabase;->setCustomAggregateFunction(Ljava/lang/String;Ljava/util/function/BinaryOperator;)V");
    }

    public void setCustomScalarFunction(String arg0, UnaryOperator<String> arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/database/sqlite/SQLiteDatabase;->setCustomScalarFunction(Ljava/lang/String;Ljava/util/function/UnaryOperator;)V");
    }

    public void setForeignKeyConstraintsEnabled(boolean arg0) {
        executeSql("PRAGMA foreign_keys = " + (arg0 ? "ON" : "OFF"), null);
    }

    public void setLocale(Locale arg0) {
        // Android installs a LOCALIZED collator here; the host engine keeps
        // its default collation, which matches an unlocalized database.
    }

    /** AOSP setLockingEnabled: deprecated no-op. */
    public void setLockingEnabled(boolean arg0) {
    }

    public void setMaxSqlCacheSize(int arg0) {
        // Statements are prepared on demand; there is no cache to size.
    }

    public long setMaximumSize(long arg0) {
        long pages = Math.max(1, arg0 / getPageSize());
        executeSql("PRAGMA max_page_count = " + pages, null);
        return getMaximumSize();
    }

    public void setPageSize(long arg0) {
        executeSql("PRAGMA page_size = " + arg0, null);
    }

    /** AOSP SQLiteSession.setTransactionSuccessful: marks the innermost frame. */
    public void setTransactionSuccessful() {
        if (transactionStack == null) {
            throw new IllegalStateException(
                    "setTransactionSuccessful called outside a transaction");
        }
        transactionStack.markedSuccessful = true;
    }

    public void setVersion(int arg0) {
        executeSql("PRAGMA user_version = " + arg0, null);
    }

    public String toString() {
        return "SQLiteDatabase{" + path + "}";
    }

    public int update(String arg0, ContentValues arg1, String arg2, String[] arg3) {
        return updateWithOnConflict(arg0, arg1, arg2, arg3, CONFLICT_NONE);
    }

    public int updateWithOnConflict(String arg0, ContentValues arg1, String arg2, String[] arg3, int arg4) {
        if (arg1 == null || arg1.isEmpty()) {
            throw new IllegalArgumentException("Empty values");
        }
        StringBuilder sql = new StringBuilder("UPDATE");
        sql.append(conflictClause(arg4));
        sql.append(' ').append(arg0).append(" SET ");
        List<Object> args = new ArrayList<>();
        for (Map.Entry<String, Object> entry : arg1.valueSet()) {
            if (args.size() > 0) {
                sql.append(',');
            }
            sql.append(entry.getKey()).append("=?");
            args.add(entry.getValue());
        }
        if (arg2 != null && !arg2.isEmpty()) {
            sql.append(" WHERE ").append(arg2);
        }
        if (arg3 != null) {
            Collections.addAll(args, arg3);
        }
        return executeUpdateDelete(sql.toString(), args.toArray());
    }

    public void validateSql(String arg0, CancellationSignal arg1) {
        synchronized (connectionLock) {
            try (PreparedStatement statement =
                    connection.prepareStatement(arg0)) {
                // Preparing validates the SQL without executing it.
            } catch (SQLException e) {
                throw mapException(e, arg0);
            }
        }
    }

    public boolean yieldIfContended() {
        return false;
    }

    public boolean yieldIfContendedSafely() {
        return false;
    }

    public boolean yieldIfContendedSafely(long arg0) {
        return false;
    }

    // ------------------------------------------------------------------
    // Execution primitives shared with SQLiteStatement.
    // ------------------------------------------------------------------

    void executeSql(String arg0, Object[] arg1) {
        synchronized (connectionLock) {
            try (PreparedStatement statement =
                    connection.prepareStatement(arg0)) {
                JdbcSQLite.bind(statement, arg1);
                statement.execute();
            } catch (SQLException e) {
                throw mapException(e, arg0);
            }
        }
    }

    int executeUpdateDelete(String arg0, Object[] arg1) {
        synchronized (connectionLock) {
            try (PreparedStatement statement =
                    connection.prepareStatement(arg0)) {
                JdbcSQLite.bind(statement, arg1);
                return statement.executeUpdate();
            } catch (SQLException e) {
                throw mapException(e, arg0);
            }
        }
    }

    long executeInsert(String arg0, Object[] arg1) {
        executeUpdateDelete(arg0, arg1);
        return getLastInsertRowId();
    }

    private long queryLong(String arg0) {
        try (Cursor cursor = rawQuery(arg0, (Object[]) null)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0;
        }
    }

    private static String buildQuery(boolean distinct, String table,
            String[] columns, String selection, String groupBy, String having,
            String orderBy, String limit) {
        StringBuilder sql = new StringBuilder("SELECT ");
        if (distinct) {
            sql.append("DISTINCT ");
        }
        if (columns == null || columns.length == 0) {
            sql.append('*');
        } else {
            sql.append(String.join(", ", columns));
        }
        sql.append(" FROM ").append(table);
        if (selection != null && !selection.isEmpty()) {
            sql.append(" WHERE ").append(selection);
        }
        if (groupBy != null && !groupBy.isEmpty()) {
            sql.append(" GROUP BY ").append(groupBy);
        }
        if (having != null && !having.isEmpty()) {
            sql.append(" HAVING ").append(having);
        }
        if (orderBy != null && !orderBy.isEmpty()) {
            sql.append(" ORDER BY ").append(orderBy);
        }
        if (limit != null && !limit.isEmpty()) {
            sql.append(" LIMIT ").append(limit);
        }
        return sql.toString();
    }

    private static String conflictClause(int algorithm) {
        switch (algorithm) {
            case CONFLICT_REPLACE:
                return " OR REPLACE";
            case CONFLICT_IGNORE:
                return " OR IGNORE";
            case CONFLICT_ABORT:
                return " OR ABORT";
            case CONFLICT_FAIL:
                return " OR FAIL";
            case CONFLICT_ROLLBACK:
                return " OR ROLLBACK";
            default:
                return "";
        }
    }

    private static SQLiteException mapException(SQLException cause,
            String sql) {
        String message = cause.getMessage();
        if (message != null && message.contains("SQLITE_CONSTRAINT")) {
            return new SQLiteConstraintException(message, cause);
        }
        if (message != null && message.contains("SQLITE_BUSY")) {
            return new SQLiteDatabaseLockedException(message, cause);
        }
        if (message != null && message.contains("SQLITE_READONLY")) {
            return new SQLiteReadOnlyDatabaseException(message, cause);
        }
        return new SQLiteException(message + " (while running: " + sql + ")",
                cause);
    }

    private static SQLiteDatabase open(String guestPath, int flags) {
        SQLiteDatabase database = new SQLiteDatabase();
        database.path = guestPath;
        database.readOnly = (flags & OPEN_READONLY) != 0;
        try {
            if (guestPath == null || ":memory:".equals(guestPath)) {
                database.path = ":memory:";
                database.connection = JdbcSQLite.openMemory();
            } else {
                java.nio.file.Path host = hostPath(guestPath);
                if (host == null) {
                    throw new SQLiteCantOpenDatabaseException(
                            "path is outside the app sandbox: " + guestPath);
                }
                database.connection =
                        JdbcSQLite.open(host, database.readOnly);
            }
        } catch (SQLException e) {
            throw new SQLiteCantOpenDatabaseException(
                    "cannot open " + guestPath + ": " + e.getMessage(), e);
        }
        if ((flags & ENABLE_WRITE_AHEAD_LOGGING) != 0) {
            database.enableWriteAheadLogging();
        }
        return database;
    }

    /**
     * Host file for a database path: guest app-data paths map through
     * {@link AppFiles}; an unconfigured (framework-test) run uses the path as
     * given so tests can open a temp file directly.
     */
    private static java.nio.file.Path hostPath(String guestPath) {
        java.nio.file.Path mapped = AppFiles.resolveGuestPath(guestPath);
        if (mapped != null) {
            return mapped;
        }
        if (AppFiles.dataDir() != null) {
            return null;
        }
        return new File(guestPath).toPath();
    }

    public static interface CursorFactory {

        public abstract Cursor newCursor(SQLiteDatabase arg0, SQLiteCursorDriver arg1, String arg2, SQLiteQuery arg3);
        }

    /** AOSP SQLiteDatabase.OpenParams: the optional open-time settings. */
        public static class OpenParams {

        private CursorFactory cursorFactory;
        private DatabaseErrorHandler errorHandler;
        private long idleConnectionTimeout;
        private String journalMode = JOURNAL_MODE_DELETE;
        private int lookasideSlotCount;
        private int lookasideSlotSize;
        private int openFlags;
        private String synchronousMode = SYNC_MODE_NORMAL;

        public SQLiteDatabase.CursorFactory getCursorFactory() {
            return cursorFactory;
        }

        public DatabaseErrorHandler getErrorHandler() {
            return errorHandler;
        }

        public long getIdleConnectionTimeout() {
            return idleConnectionTimeout;
        }

        public String getJournalMode() {
            return journalMode;
        }

        public int getLookasideSlotCount() {
            return lookasideSlotCount;
        }

        public int getLookasideSlotSize() {
            return lookasideSlotSize;
        }

        public int getOpenFlags() {
            return openFlags;
        }

        public String getSynchronousMode() {
            return synchronousMode;
        }

        /** AOSP OpenParams.Builder: accumulates the open-time settings. */
        public static final class Builder {
            private final OpenParams params = new OpenParams();

            public Builder setCursorFactory(CursorFactory factory) {
                params.cursorFactory = factory;
                return this;
            }

            public Builder setErrorHandler(DatabaseErrorHandler handler) {
                params.errorHandler = handler;
                return this;
            }

            public Builder setIdleConnectionTimeout(long timeout) {
                params.idleConnectionTimeout = timeout;
                return this;
            }

            public Builder setJournalMode(String mode) {
                params.journalMode = mode;
                return this;
            }

            public Builder setLookasideConfig(int slotSize, int slotCount) {
                params.lookasideSlotSize = slotSize;
                params.lookasideSlotCount = slotCount;
                return this;
            }

            public Builder setOpenFlags(int flags) {
                params.openFlags = flags;
                return this;
            }

            public Builder setSynchronousMode(String mode) {
                params.synchronousMode = mode;
                return this;
            }

            public OpenParams build() {
                return params;
            }
        }
        }
    }
