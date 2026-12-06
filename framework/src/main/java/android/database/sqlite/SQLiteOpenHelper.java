package android.database.sqlite;

import android.content.Context;
import android.database.DatabaseErrorHandler;

/**
 * AOSP SQLiteOpenHelper: owns one database per helper, runs the schema
 * callbacks inside a transaction when the stored user_version differs, and
 * shares the open handle between readers and writers. The database itself is
 * the host SQLite engine (see {@link SQLiteDatabase}), so onCreate/onUpgrade
 * execute real DDL on the app's own file.
 */
public abstract class SQLiteOpenHelper {

    private final Context context;
    private final String name;
    private final SQLiteDatabase.CursorFactory factory;
    private final int newVersion;
    private SQLiteDatabase database;
    private boolean initializing;
    private boolean writeAheadLogging;
    private SQLiteDatabase.OpenParams openParams;

    public SQLiteOpenHelper(Context context, String name,
            SQLiteDatabase.CursorFactory factory, int version) {
        this(context, name, factory, version, (DatabaseErrorHandler) null);
    }

    public SQLiteOpenHelper(Context context, String name,
            SQLiteDatabase.CursorFactory factory, int version,
            DatabaseErrorHandler errorHandler) {
        if (version < 1) {
            throw new IllegalArgumentException("Version must be >= 1, was "
                    + version);
        }
        this.context = context;
        this.name = name;
        this.factory = factory;
        this.newVersion = version;
    }

    public SQLiteOpenHelper(Context context, String name,
            SQLiteDatabase.CursorFactory factory, int version,
            int minimumSupportedVersion, DatabaseErrorHandler errorHandler) {
        this(context, name, factory, version, errorHandler);
    }

    public SQLiteOpenHelper(Context context, String name,
            SQLiteDatabase.CursorFactory factory, int version,
            SQLiteDatabase.OpenParams openParams) {
        this(context, name, factory, version, (DatabaseErrorHandler) null);
        this.openParams = openParams;
    }

    /** Opens (upgrading when needed) the database for writing. */
    public synchronized SQLiteDatabase getWritableDatabase() {
        if (database != null && database.isOpen() && !database.isReadOnly()) {
            return database;
        }
        if (initializing) {
            throw new IllegalStateException(
                    "getWritableDatabase called recursively");
        }
        initializing = true;
        try {
            SQLiteDatabase db = openParams != null
                    ? SQLiteDatabase.openDatabase(
                            context.getDatabasePath(name), openParams)
                    : SQLiteDatabase.openOrCreateDatabase(
                            context.getDatabasePath(name), factory);
            configure(db);
            database = db;
            return db;
        } finally {
            initializing = false;
        }
    }

    /**
     * AOSP getReadableDatabase: the same shared handle; if the file can only
     * be opened read-only, that handle is returned instead.
     */
    public synchronized SQLiteDatabase getReadableDatabase() {
        try {
            return getWritableDatabase();
        } catch (SQLiteException e) {
            SQLiteDatabase db = SQLiteDatabase.openDatabase(
                    context.getDatabasePath(name).getPath(), factory,
                    SQLiteDatabase.OPEN_READONLY);
            database = db;
            return db;
        }
    }

    public synchronized void close() {
        if (database != null) {
            database.close();
            database = null;
        }
    }

    public String getDatabaseName() {
        return name;
    }

    /** Called before the version check, for connection-wide settings. */
    public void onConfigure(SQLiteDatabase db) {
    }

    public abstract void onCreate(SQLiteDatabase db);

    public abstract void onUpgrade(SQLiteDatabase db, int oldVersion,
            int newVersion);

    /** AOSP default: throws when the file is newer than the app expects. */
    public void onDowngrade(SQLiteDatabase db, int oldVersion,
            int newVersion) {
        throw new SQLiteException("Can't downgrade database from version "
                + oldVersion + " to " + newVersion);
    }

    /** Called once the database is open and at the requested version. */
    public void onOpen(SQLiteDatabase db) {
    }

    /** AOSP setWriteAheadLoggingEnabled: applied on the next open. */
    public synchronized void setWriteAheadLoggingEnabled(boolean enabled) {
        writeAheadLogging = enabled;
        if (database != null && database.isOpen()) {
            if (enabled) {
                database.enableWriteAheadLogging();
            } else {
                database.disableWriteAheadLogging();
            }
        }
    }

    /** AOSP setLookasideConfig: no lookaside allocator on the host driver. */
    public void setLookasideConfig(int slotSize, int slotCount) {
    }

    /** AOSP setOpenParams: takes effect on the next (re)open. */
    public void setOpenParams(SQLiteDatabase.OpenParams openParams) {
        this.openParams = openParams;
    }

    public void setIdleConnectionTimeout(long idleTimeoutMs) {
    }

    private void configure(SQLiteDatabase db) {
        if (writeAheadLogging) {
            db.enableWriteAheadLogging();
        }
        onConfigure(db);
        int version = db.getVersion();
        if (version != newVersion) {
            db.beginTransaction();
            try {
                if (version == 0) {
                    onCreate(db);
                } else if (version > newVersion) {
                    onDowngrade(db, version, newVersion);
                } else {
                    onUpgrade(db, version, newVersion);
                }
                db.setVersion(newVersion);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
        onOpen(db);
    }
}
