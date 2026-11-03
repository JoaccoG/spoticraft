package io.github.joaccog.spoticraft.infra.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

/**
 * An SQLite database file whose schema is brought up to date when it opens (ADR-0007). The database records how many
 * {@link SqlMigration}s it has applied in its {@code user_version}, and applies the rest in order, each in its own
 * transaction. Work runs on one connection, one transaction at a time.
 */
public final class SqliteDatabase implements AutoCloseable {
    private static final int BUSY_TIMEOUT_MILLIS = 5000;

    private final Path file;
    private final Connection connection;

    private SqliteDatabase(Path file, Connection connection) {
        this.file = file;
        this.connection = connection;
    }

    /**
     * Opens a database file, creating it and its folder when they do not exist, and applies the migrations it lacks.
     *
     * @throws IOException when the file cannot be opened, a migration fails, or a newer Spoticraft wrote the file
     */
    public static SqliteDatabase open(Path file, List<SqlMigration> migrations) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        SQLiteConfig config = new SQLiteConfig();
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.enforceForeignKeys(true);
        config.setBusyTimeout(BUSY_TIMEOUT_MILLIS);
        // The data source loads the driver itself, which DriverManager cannot do reliably from a mod's class loader.
        SQLiteDataSource source = new SQLiteDataSource(config);
        source.setUrl("jdbc:sqlite:" + file.toAbsolutePath());
        Connection connection;
        try {
            connection = source.getConnection();
        } catch (SQLException e) {
            throw new IOException(file.getFileName() + ": could not open it: " + e.getMessage(), e);
        }
        SqliteDatabase database = new SqliteDatabase(file, connection);
        try {
            database.migrate(migrations);
        } catch (IOException | RuntimeException e) {
            database.close();
            throw e;
        }
        return database;
    }

    /** Runs work in one transaction, which it commits when the work returns and rolls back when it throws. */
    public synchronized <T extends @Nullable Object> T transaction(Work<T> work) throws IOException {
        try {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IOException(file.getFileName() + ": " + e.getMessage(), e);
        }
    }

    /** How many migrations the file has applied. */
    public int schemaVersion() throws IOException {
        return transaction(SqliteDatabase::userVersion);
    }

    @Override
    public synchronized void close() throws IOException {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new IOException(file.getFileName() + ": could not close it: " + e.getMessage(), e);
        }
    }

    private void migrate(List<SqlMigration> migrations) throws IOException {
        int applied = schemaVersion();
        if (applied > migrations.size()) {
            throw new IOException(file.getFileName() + ": a newer Spoticraft wrote it with schema version " + applied
                    + ", and this one reads up to " + migrations.size());
        }
        for (int version = applied; version < migrations.size(); version++) {
            SqlMigration migration = migrations.get(version);
            int next = version + 1;
            transaction(connection -> {
                try (Statement statement = connection.createStatement()) {
                    for (String sql : migration.statements()) {
                        statement.execute(sql);
                    }
                    statement.execute("PRAGMA user_version = " + next);
                }
                return null;
            });
        }
    }

    private static int userVersion(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("PRAGMA user_version")) {
            return result.getInt(1);
        }
    }

    /** Work on the database's connection. */
    @FunctionalInterface
    public interface Work<T extends @Nullable Object> {
        T run(Connection connection) throws SQLException;
    }
}
