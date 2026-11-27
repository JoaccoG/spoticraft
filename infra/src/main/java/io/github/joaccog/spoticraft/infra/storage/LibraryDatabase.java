package io.github.joaccog.spoticraft.infra.storage;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The library's SQLite file, {@code library.db} in the data directory (ADR-0007). Every table of the library lives in
 * it, so its migrations are one list for the whole file. It opens on first use, and opens again after it closes.
 */
@Singleton
public final class LibraryDatabase implements AutoCloseable {
    static final String FILE_NAME = "library.db";

    /**
     * The schema of the library, one step per entry. New steps go at the end, and a step that shipped never changes.
     */
    static final List<SqlMigration> MIGRATIONS = List.of(
            SqlMigration.of(
                    """
                            CREATE TABLE listens (
                                id INTEGER PRIMARY KEY,
                                track_id TEXT NOT NULL,
                                started_at INTEGER NOT NULL,
                                played_ms INTEGER NOT NULL,
                                outcome TEXT NOT NULL CHECK (outcome IN ('finished', 'stopped', 'failed'))
                            )""",
                    "CREATE INDEX listens_by_start ON listens (started_at)",
                    "CREATE INDEX listens_by_track ON listens (track_id)"),
            SqlMigration.of("""
                            CREATE TABLE file_hashes (
                                path TEXT PRIMARY KEY,
                                size INTEGER NOT NULL,
                                modified_ms INTEGER NOT NULL,
                                sha256 TEXT NOT NULL
                            )"""));

    private final DataDirectory directory;
    private @Nullable SqliteDatabase database;

    @Inject
    public LibraryDatabase(DataDirectory directory) {
        this.directory = directory;
    }

    /** The open database, which opens and migrates the file the first time. */
    public synchronized SqliteDatabase get() throws IOException {
        SqliteDatabase open = database;
        if (open == null) {
            open = SqliteDatabase.open(path(), MIGRATIONS);
            database = open;
        }
        return open;
    }

    public Path path() {
        return directory.path().resolve(FILE_NAME);
    }

    /** Closes the file, which also folds the write-ahead log into it. */
    @Override
    public synchronized void close() throws IOException {
        SqliteDatabase open = database;
        database = null;
        if (open != null) {
            open.close();
        }
    }
}
