package io.github.joaccog.spoticraft.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqliteDatabaseTest {
    private static final SqlMigration CREATE_PLAYS = SqlMigration.of("CREATE TABLE plays (track TEXT NOT NULL)");
    private static final SqlMigration ADD_SECONDS = SqlMigration.of(
            "ALTER TABLE plays ADD COLUMN seconds INTEGER NOT NULL DEFAULT 0",
            "CREATE INDEX plays_track ON plays (track)");

    @TempDir
    Path folder;

    @Test
    void createsTheFileAndItsFolderAndAppliesEveryMigration() throws IOException {
        Path file = folder.resolve("spoticraft/library.db");

        try (SqliteDatabase database = SqliteDatabase.open(file, List.of(CREATE_PLAYS, ADD_SECONDS))) {
            insert(database, "minecraft:music/game/sweden", 215);

            assertThat(database.schemaVersion()).isEqualTo(2);
            assertThat(tracks(database)).containsExactly("minecraft:music/game/sweden");
        }
        assertThat(file).exists();
    }

    @Test
    void appliesOnlyTheMigrationsAnOlderFileLacksAndKeepsItsData() throws IOException {
        Path file = folder.resolve("library.db");
        try (SqliteDatabase database = SqliteDatabase.open(file, List.of(CREATE_PLAYS))) {
            database.transaction(connection -> {
                connection.createStatement().execute("INSERT INTO plays (track) VALUES ('minecraft:records/cat')");
                return null;
            });
        }

        try (SqliteDatabase database = SqliteDatabase.open(file, List.of(CREATE_PLAYS, ADD_SECONDS))) {
            assertThat(database.schemaVersion()).isEqualTo(2);
            assertThat(tracks(database)).containsExactly("minecraft:records/cat");
        }
    }

    @Test
    void refusesAFileFromANewerSpoticraft() throws IOException {
        Path file = folder.resolve("library.db");
        SqliteDatabase.open(file, List.of(CREATE_PLAYS, ADD_SECONDS)).close();

        assertThatThrownBy(() -> SqliteDatabase.open(file, List.of(CREATE_PLAYS)))
                .isInstanceOf(IOException.class)
                .hasMessage(
                        "library.db: a newer Spoticraft wrote it with schema version 2, and this one reads up to 1");
    }

    @Test
    void leavesTheSchemaAsItWasWhenAMigrationFails() throws IOException {
        Path file = folder.resolve("library.db");
        SqliteDatabase.open(file, List.of(CREATE_PLAYS)).close();
        SqlMigration broken = SqlMigration.of(
                "ALTER TABLE plays ADD COLUMN seconds INTEGER NOT NULL DEFAULT 0", "CREATE TABLE plays (oops)");

        assertThatThrownBy(() -> SqliteDatabase.open(file, List.of(CREATE_PLAYS, broken)))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("table plays already exists");

        try (SqliteDatabase database = SqliteDatabase.open(file, List.of(CREATE_PLAYS, ADD_SECONDS))) {
            assertThat(database.schemaVersion()).isEqualTo(2);
        }
    }

    @Test
    void rollsBackATransactionThatFails() throws IOException {
        try (SqliteDatabase database =
                SqliteDatabase.open(folder.resolve("library.db"), List.of(CREATE_PLAYS, ADD_SECONDS))) {
            assertThatThrownBy(() -> database.transaction(connection -> {
                        insert(connection, "minecraft:records/cat", 185);
                        throw new SQLException("Disk full");
                    }))
                    .isInstanceOf(IOException.class)
                    .hasMessage("library.db: Disk full");

            assertThat(tracks(database)).isEmpty();
        }
    }

    @Test
    void writesAheadOfTheMainFile() throws IOException {
        try (SqliteDatabase database = SqliteDatabase.open(folder.resolve("library.db"), List.of(CREATE_PLAYS))) {
            String mode = database.transaction(connection -> {
                try (ResultSet result = connection.createStatement().executeQuery("PRAGMA journal_mode")) {
                    return result.getString(1);
                }
            });

            assertThat(mode).isEqualTo("wal");
        }
        assertThat(Files.exists(folder.resolve("library.db"))).isTrue();
    }

    private static void insert(SqliteDatabase database, String track, int seconds) throws IOException {
        database.transaction(connection -> {
            insert(connection, track, seconds);
            return null;
        });
    }

    private static void insert(Connection connection, String track, int seconds) throws SQLException {
        try (PreparedStatement insert =
                connection.prepareStatement("INSERT INTO plays (track, seconds) VALUES (?, ?)")) {
            insert.setString(1, track);
            insert.setInt(2, seconds);
            insert.executeUpdate();
        }
    }

    private static List<String> tracks(SqliteDatabase database) throws IOException {
        return database.transaction(connection -> {
            List<String> tracks = new ArrayList<>();
            try (ResultSet result = connection.createStatement().executeQuery("SELECT track FROM plays")) {
                while (result.next()) {
                    tracks.add(result.getString(1));
                }
            }
            return tracks;
        });
    }
}
