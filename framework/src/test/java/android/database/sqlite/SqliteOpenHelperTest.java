package android.database.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tartine.fw.AppFiles;

/** Host-SQLite behavior behind the Android database API. */
class SqliteOpenHelperTest {
    @TempDir
    Path temp;

    @AfterEach
    void resetSeams() {
        AppFiles.reset();
    }

    @Test
    void helperCreatesReadsAndUpgradesTheSchema() {
        AppFiles.configure(temp);
        Helper helper = new Helper(new Context(), 1);
        try (SQLiteDatabase db = helper.getWritableDatabase()) {
            assertTrue(db.isOpen());
            assertEquals(1, db.getVersion());
            assertEquals(1, helper.creates);
            assertEquals(0, helper.upgrades);

            ContentValues values = new ContentValues();
            values.put("name", "lunch");
            values.put("amount", 1250L);
            long id = db.insert("expenses", null, values);
            assertTrue(id > 0);

            try (Cursor cursor = db.rawQuery(
                    "SELECT name, amount FROM expenses WHERE amount > ?",
                    new String[] {"1000"})) {
                assertEquals(1, cursor.getCount());
                assertTrue(cursor.moveToFirst());
                assertEquals("lunch", cursor.getString(0));
                assertEquals(1250L, cursor.getLong(1));
                assertEquals(Cursor.FIELD_TYPE_STRING, cursor.getType(0));
                assertEquals(Cursor.FIELD_TYPE_INTEGER, cursor.getType(1));
                assertEquals(0, cursor.getColumnIndexOrThrow("name"));
            }
        }

        // A new helper at a higher version runs onUpgrade on the same file.
        Helper upgraded = new Helper(new Context(), 2);
        try (SQLiteDatabase second = upgraded.getWritableDatabase()) {
            assertEquals(2, second.getVersion());
            assertEquals(1, upgraded.upgrades);
            try (Cursor cursor = second.rawQuery(
                    "SELECT COUNT(*) FROM expenses", null)) {
                assertTrue(cursor.moveToFirst());
                assertEquals(1, cursor.getInt(0));
            }
        }
    }

    @Test
    void transactionsCommitOrRollBackRealChanges() {
        AppFiles.configure(temp);
        Helper helper = new Helper(new Context(), 1);
        try (SQLiteDatabase db = helper.getWritableDatabase()) {
            db.beginTransaction();
            assertTrue(db.inTransaction());
            assertTrue(db.isDbLockedByCurrentThread());
            db.execSQL("INSERT INTO expenses(name, amount) VALUES('a', 1)");
            db.setTransactionSuccessful();
            db.endTransaction();
            assertFalse(db.inTransaction());
            assertEquals(1, count(db));

            db.beginTransaction();
            db.execSQL("INSERT INTO expenses(name, amount) VALUES('b', 2)");
            db.endTransaction();
            assertEquals(1, count(db), "an unmarked transaction rolls back");
            assertThrows(IllegalStateException.class, db::endTransaction);
        }
    }

    @Test
    void nestedTransactionsShareTheOutermostCommit() {
        AppFiles.configure(temp);
        Helper helper = new Helper(new Context(), 1);
        try (SQLiteDatabase db = helper.getWritableDatabase()) {
            // AOSP SQLiteSession stacks nested frames instead of rejecting
            // them: Room's withTransaction blocks nest legitimately.
            db.beginTransactionNonExclusive();
            db.execSQL("INSERT INTO expenses(name, amount) VALUES('a', 1)");
            db.beginTransactionNonExclusive();
            assertTrue(db.inTransaction());
            db.execSQL("INSERT INTO expenses(name, amount) VALUES('b', 2)");
            db.setTransactionSuccessful();
            db.endTransaction();
            assertTrue(db.inTransaction(), "the outer frame is still open");
            db.setTransactionSuccessful();
            db.endTransaction();
            assertFalse(db.inTransaction());
            assertEquals(2, count(db));
        }
    }

    @Test
    void failedNestedFrameRollsBackTheWholeTransaction() {
        AppFiles.configure(temp);
        Helper helper = new Helper(new Context(), 1);
        try (SQLiteDatabase db = helper.getWritableDatabase()) {
            db.beginTransaction();
            db.execSQL("INSERT INTO expenses(name, amount) VALUES('a', 1)");
            db.beginTransaction();
            db.execSQL("INSERT INTO expenses(name, amount) VALUES('b', 2)");
            db.endTransaction();
            db.setTransactionSuccessful();
            db.endTransaction();

            assertFalse(db.inTransaction());
            assertEquals(0, count(db),
                    "the unmarked inner frame fails its parent");
        }
    }

    @Test
    void statementsBindValuesAndReportResults() {
        AppFiles.configure(temp);
        Helper helper = new Helper(new Context(), 1);
        SQLiteDatabase db = helper.getWritableDatabase();
        try (db) {
            db.execSQL("INSERT INTO expenses(name, amount) VALUES('a', 1)");

            try (SQLiteStatement insert = db.compileStatement(
                    "INSERT INTO expenses(name, amount) VALUES(?, ?)")) {
                insert.bindString(1, "b");
                insert.bindLong(2, 42L);
                assertEquals(2L, insert.executeInsert());
            }
            assertEquals(2, count(db));

            try (SQLiteStatement scalar = db.compileStatement(
                    "SELECT amount FROM expenses WHERE name = ?")) {
                scalar.bindString(1, "b");
                assertEquals(42L, scalar.simpleQueryForLong());
                scalar.bindString(1, "a");
                assertEquals("1", scalar.simpleQueryForString());
            }

            ContentValues updated = new ContentValues();
            updated.put("amount", 43);
            assertEquals(1, db.update("expenses", updated, "name = ?",
                    new String[] {"b"}));
            assertEquals(1, db.delete("expenses", "name = ?",
                    new String[] {"a"}));
            assertEquals(1, count(db));

            try (Cursor empty = db.rawQuery(
                    "SELECT * FROM expenses WHERE name = 'zz'", null)) {
                assertEquals(0, empty.getCount());
                assertFalse(empty.moveToFirst());
            }
            assertTrue(db.isOpen());
        }
        assertFalse(db.isOpen());
    }

    private static int count(SQLiteDatabase db) {
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM expenses",
                null)) {
            assertTrue(cursor.moveToFirst());
            return cursor.getInt(0);
        }
    }

    /** Versioned schema helper with callback counters. */
    private static final class Helper extends SQLiteOpenHelper {
        private int creates;
        private int upgrades;

        Helper(Context context, int version) {
            super(context, "app.db", null, version);
            assertNotNull(context);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            creates++;
            db.execSQL("CREATE TABLE expenses("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "name TEXT, amount INTEGER)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion,
                int newVersion) {
            upgrades++;
        }
    }
}
