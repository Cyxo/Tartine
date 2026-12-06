package tartine.fw;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Host SQLite connection seam behind {@code android.database.sqlite}.
 *
 * <p>The desktop shell runs the real SQLite engine through the Xerial JDBC
 * driver (Apache-2.0, host native library - the same kind of host dependency
 * as the renderer's Skija). Guest SQL therefore gets genuine SQLite behavior:
 * constraints, transactions, type affinity, rowids and query results. The
 * guest-facing classes translate their Android API onto this seam; no guest
 * ARM library is involved.
 */
public final class JdbcSQLite {
    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private JdbcSQLite() {
    }

    /** Opens (creating when needed) the database at a host path. */
    public static Connection open(Path path, boolean readOnly)
            throws SQLException {
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Connection connection = DriverManager.getConnection(
                    "jdbc:sqlite:" + path.toAbsolutePath());
            connection.setAutoCommit(true);
            if (readOnly) {
                connection.setReadOnly(true);
            }
            return connection;
        } catch (SQLException | RuntimeException e) {
            throw e;
        } catch (java.io.IOException e) {
            throw new SQLException("cannot create database directory", e);
        }
    }

    /** Opens a private in-memory database ({@code :memory:}). */
    public static Connection openMemory() throws SQLException {
        Connection connection =
                DriverManager.getConnection("jdbc:sqlite::memory:");
        connection.setAutoCommit(true);
        return connection;
    }

    /** Binds Android argument values positionally (1-based, like SQLite). */
    public static void bind(PreparedStatement statement, Object[] args)
            throws SQLException {
        if (args == null) {
            return;
        }
        for (int i = 0; i < args.length; i++) {
            bindOne(statement, i + 1, args[i]);
        }
    }

    private static void bindOne(PreparedStatement statement, int index,
            Object value) throws SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.NULL);
        } else if (value instanceof byte[]) {
            statement.setBytes(index, (byte[]) value);
        } else if (value instanceof Integer || value instanceof Short
                || value instanceof Byte) {
            statement.setInt(index, ((Number) value).intValue());
        } else if (value instanceof Long) {
            statement.setLong(index, (Long) value);
        } else if (value instanceof Double || value instanceof Float) {
            statement.setDouble(index, ((Number) value).doubleValue());
        } else if (value instanceof Boolean) {
            statement.setInt(index, (Boolean) value ? 1 : 0);
        } else {
            statement.setString(index, value.toString());
        }
    }

    /** Reads one result column as the closest Android cursor value. */
    public static Object value(ResultSet results, int column)
            throws SQLException {
        Object value = results.getObject(column);
        if (value == null) {
            return null;
        }
        if (value instanceof Integer || value instanceof Short
                || value instanceof Byte) {
            return ((Number) value).longValue();
        }
        return value;
    }
}
