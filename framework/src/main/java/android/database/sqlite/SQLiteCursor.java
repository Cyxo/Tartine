package android.database.sqlite;

import android.content.ContentResolver;
import android.database.CharArrayBuffer;
import android.database.ContentObserver;
import android.database.Cursor;
import android.database.DataSetObserver;
import android.net.Uri;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;

/**
 * AOSP SQLiteCursor over host SQLite results. Rows are materialized when the
 * query runs (the platform reads them through a CursorWindow), so every
 * Cursor accessor - position movement, typed getters, column lookup - keeps
 * the documented behavior and a query result stays valid after the JDBC
 * statement is closed.
 */
public class SQLiteCursor implements Cursor {

    private final String[] columnNames;
    private final List<Object[]> rows;
    private int position = -1;
    private boolean closed;
    private Bundle extras = new Bundle();

    SQLiteCursor(String[] columnNames, List<Object[]> rows) {
        this.columnNames = columnNames;
        this.rows = rows;
    }

    /** Scratch mirror constructor (SkeletonGen): an empty result. */
    public SQLiteCursor() {
        this(new String[0], new ArrayList<>());
    }

    /**
     * AOSP SQLiteCursor(driver, editTable, query): runs the query the guest
     * cursor factory just bound and exposes its rows. Room binds selection
     * arguments through exactly this constructor.
     */
    public SQLiteCursor(SQLiteCursorDriver driver, String editTable,
            SQLiteQuery query) {
        this(execute(query));
    }

    private SQLiteCursor(SQLiteCursor results) {
        this(results.columnNames, results.rows);
    }

    private static SQLiteCursor execute(SQLiteQuery query) {
        return (SQLiteCursor) query.database.rawQuery(query.sql,
                query.args());
    }

    @Override
    public void close() {
        closed = true;
    }

    @Override
    public void copyStringToBuffer(int columnIndex, CharArrayBuffer buffer) {
        String value = getString(columnIndex);
        buffer.data = value == null ? new char[0]
                : value.toCharArray();
        buffer.sizeCopied = buffer.data.length;
    }

    @Override
    public void deactivate() {
        close();
    }

    @Override
    public byte[] getBlob(int columnIndex) {
        Object value = value(columnIndex);
        return value instanceof byte[] ? (byte[]) value : null;
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public int getColumnIndex(String columnName) {
        for (int i = 0; i < columnNames.length; i++) {
            if (columnNames[i].equalsIgnoreCase(columnName)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int getColumnIndexOrThrow(String columnName) {
        int index = getColumnIndex(columnName);
        if (index < 0) {
            throw new IllegalArgumentException(
                    "column '" + columnName + "' does not exist");
        }
        return index;
    }

    @Override
    public String getColumnName(int columnIndex) {
        return columnNames[columnIndex];
    }

    @Override
    public String[] getColumnNames() {
        return columnNames.clone();
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public double getDouble(int columnIndex) {
        Object value = value(columnIndex);
        return value instanceof Number ? ((Number) value).doubleValue()
                : value == null ? 0 : Double.parseDouble(value.toString());
    }

    @Override
    public Bundle getExtras() {
        return extras;
    }

    @Override
    public float getFloat(int columnIndex) {
        return (float) getDouble(columnIndex);
    }

    @Override
    public int getInt(int columnIndex) {
        return (int) getLong(columnIndex);
    }

    @Override
    public long getLong(int columnIndex) {
        Object value = value(columnIndex);
        return value instanceof Number ? ((Number) value).longValue()
                : value == null ? 0 : Long.parseLong(value.toString());
    }

    @Override
    public Uri getNotificationUri() {
        return null;
    }

    @Override
    public int getPosition() {
        return position;
    }

    @Override
    public short getShort(int columnIndex) {
        return (short) getLong(columnIndex);
    }

    @Override
    public String getString(int columnIndex) {
        Object value = value(columnIndex);
        return value == null ? null : value.toString();
    }

    @Override
    public int getType(int columnIndex) {
        Object value = value(columnIndex);
        if (value == null) {
            return FIELD_TYPE_NULL;
        }
        if (value instanceof byte[]) {
            return FIELD_TYPE_BLOB;
        }
        if (value instanceof Integer || value instanceof Long
                || value instanceof Short || value instanceof Byte
                || value instanceof Boolean) {
            return FIELD_TYPE_INTEGER;
        }
        if (value instanceof Float || value instanceof Double) {
            return FIELD_TYPE_FLOAT;
        }
        return FIELD_TYPE_STRING;
    }

    @Override
    public boolean getWantsAllOnMoveCalls() {
        return false;
    }

    @Override
    public boolean isAfterLast() {
        return position >= rows.size();
    }

    @Override
    public boolean isBeforeFirst() {
        return position < 0;
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    @Override
    public boolean isFirst() {
        return position == 0 && !rows.isEmpty();
    }

    @Override
    public boolean isLast() {
        return !rows.isEmpty() && position == rows.size() - 1;
    }

    @Override
    public boolean isNull(int columnIndex) {
        return value(columnIndex) == null;
    }

    @Override
    public boolean move(int offset) {
        return moveToPosition(position + offset);
    }

    @Override
    public boolean moveToFirst() {
        return moveToPosition(0);
    }

    @Override
    public boolean moveToLast() {
        return moveToPosition(rows.size() - 1);
    }

    @Override
    public boolean moveToNext() {
        return moveToPosition(position + 1);
    }

    @Override
    public boolean moveToPosition(int newPosition) {
        position = newPosition;
        return newPosition >= 0 && newPosition < rows.size();
    }

    @Override
    public boolean moveToPrevious() {
        return moveToPosition(position - 1);
    }

    @Override
    public void registerContentObserver(ContentObserver observer) {
        // In-process results have no change notification source.
    }

    @Override
    public void registerDataSetObserver(DataSetObserver observer) {
        // Materialized results never change underneath the observer.
    }

    @Override
    public boolean requery() {
        return false;
    }

    @Override
    public Bundle respond(Bundle bundle) {
        return new Bundle();
    }

    @Override
    public void setExtras(Bundle bundle) {
        extras = bundle == null ? new Bundle() : bundle;
    }

    @Override
    public void setNotificationUri(ContentResolver resolver, Uri uri) {
        // No content-provider notifications on the desktop shell.
    }

    @Override
    public void unregisterContentObserver(ContentObserver observer) {
        // Matches registerContentObserver: nothing was registered.
    }

    @Override
    public void unregisterDataSetObserver(DataSetObserver observer) {
        // Matches registerDataSetObserver: nothing was registered.
    }

    private Object value(int columnIndex) {
        if (position < 0 || position >= rows.size()) {
            throw new SQLiteMisuseException(
                    "cursor is not positioned on a row: " + position);
        }
        return rows.get(position)[columnIndex];
    }
}
