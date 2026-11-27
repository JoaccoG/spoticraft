package io.github.joaccog.spoticraft.infra.sources;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.infra.storage.LibraryDatabase;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileHashesTest {
    /** The SHA-256 of the four bytes "test". */
    private static final String TEST = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @TempDir
    Path folder;

    @Test
    void hashesAFile() throws IOException {
        Path song = write("song.mp3", "test");
        try (LibraryDatabase library = new LibraryDatabase(() -> folder.resolve("library"))) {
            assertThat(new FileHashes(library).of(song)).isEqualTo(TEST);
        }
    }

    @Test
    void remembersTheHashOfAFileThatDidNotChange() throws IOException {
        Path song = write("song.mp3", "test");
        try (LibraryDatabase library = new LibraryDatabase(() -> folder.resolve("library"))) {
            FileHashes hashes = new FileHashes(library);
            hashes.of(song);
            FileTime modified = Files.getLastModifiedTime(song);
            // Same size and time of change: the table answers without reading the new content.
            Files.writeString(song, "nope", StandardCharsets.US_ASCII);
            Files.setLastModifiedTime(song, modified);

            assertThat(hashes.of(song)).isEqualTo(TEST);
        }
    }

    @Test
    void hashesAgainAFileThatChanged() throws IOException {
        Path song = write("song.mp3", "nope");
        try (LibraryDatabase library = new LibraryDatabase(() -> folder.resolve("library"))) {
            FileHashes hashes = new FileHashes(library);
            hashes.of(song);
            Files.writeString(song, "test", StandardCharsets.US_ASCII);
            Files.setLastModifiedTime(
                    song, FileTime.fromMillis(Files.getLastModifiedTime(song).toMillis() + 2000));

            assertThat(hashes.of(song)).isEqualTo(TEST);
        }
    }

    @Test
    void forgetsTheFilesTheLibraryNoLongerHas() throws IOException {
        Path kept = write("kept.mp3", "test");
        Path gone = write("gone.mp3", "nope");
        try (LibraryDatabase library = new LibraryDatabase(() -> folder.resolve("library"))) {
            FileHashes hashes = new FileHashes(library);
            hashes.of(kept);
            hashes.of(gone);

            hashes.keepOnly(List.of(kept));

            assertThat(paths(library))
                    .containsExactly(kept.toAbsolutePath().normalize().toString());
        }
    }

    private Path write(String name, String content) throws IOException {
        return Files.writeString(folder.resolve(name), content, StandardCharsets.US_ASCII);
    }

    private static List<String> paths(LibraryDatabase library) throws IOException {
        return library.get().transaction(connection -> {
            try (PreparedStatement select = connection.prepareStatement("SELECT path FROM file_hashes");
                    ResultSet rows = select.executeQuery()) {
                List<String> paths = new ArrayList<>();
                while (rows.next()) {
                    paths.add(rows.getString(1));
                }
                return paths;
            }
        });
    }
}
