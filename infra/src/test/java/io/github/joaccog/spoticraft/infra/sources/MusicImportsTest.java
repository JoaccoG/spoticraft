package io.github.joaccog.spoticraft.infra.sources;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import io.github.joaccog.spoticraft.infra.storage.LibraryDatabase;
import io.github.joaccog.spoticraft.infra.tags.TagReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MusicImportsTest {
    private static final Duration PATIENCE = Duration.ofSeconds(15);

    @TempDir
    Path folder;

    private final List<String> problems = new CopyOnWriteArrayList<>();
    private Path library;
    private Path music;
    private LibraryDatabase database;
    private ImportedMusic imported;
    private MusicImports imports;

    @BeforeEach
    void open() throws IOException {
        library = Files.createDirectories(folder.resolve("library"));
        music = Files.createDirectories(folder.resolve("Music"));
        database = new LibraryDatabase(() -> library);
        ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {});
        imported = new ImportedMusic(
                () -> library, new FileHashes(database), new MusicFoldersFile(() -> library), new TagReader(), events);
        imports = new MusicImports(imported);
    }

    @AfterEach
    void close() throws IOException {
        imports.close();
        database.close();
    }

    @Test
    void findsTheMusicOfTheFoldersChosenBefore() throws IOException {
        write(music.resolve("Song.mp3"), "one");
        new MusicFoldersFile(() -> library).save(List.of(music));

        imports.start(problems::add);

        await(() -> imported.tracks().size() == 1);
        assertThat(imports.folders()).containsExactly(music.toAbsolutePath());
        assertThat(problems).isEmpty();
    }

    @Test
    void findsAFileAddedToAFolderWhileTheGameRuns() throws IOException {
        imports.start(problems::add);
        imports.addFolder(music);
        await(() -> imports.folders().size() == 1);

        write(music.resolve("Album/Song.mp3"), "one");

        await(() -> imported.tracks().size() == 1);
        assertThat(imported.tracks()).extracting(track -> track.tags().title()).containsExactly("Song");
    }

    @Test
    void dropsAFileDeletedFromAFolderWhileTheGameRuns() throws IOException {
        Path song = write(music.resolve("Song.mp3"), "one");
        imports.start(problems::add);
        imports.addFolder(music);
        await(() -> imported.tracks().size() == 1);

        Files.delete(song);

        await(() -> imported.tracks().isEmpty());
    }

    @Test
    void copiesFilesAndDeletesTheCopies() throws IOException {
        Path song = write(folder.resolve("Downloads/Song.mp3"), "one");
        imports.start(problems::add);

        imports.importFiles(List.of(song));
        await(() -> imported.tracks().size() == 1);
        String id = imported.tracks().getFirst().id();
        assertThat(imports.isCopy(id)).isTrue();
        imports.remove(id);

        await(() -> imported.tracks().isEmpty());
        assertThat(song).exists();
    }

    @Test
    void reportsWhatItSkips() {
        imports.start(problems::add);

        imports.addFolder(folder.resolve("Gone"));

        await(() -> !problems.isEmpty());
        assertThat(problems).containsExactly(folder.resolve("Gone").toAbsolutePath() + ": the folder is missing");
    }

    private static Path write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content, StandardCharsets.US_ASCII);
    }

    private static void await(BooleanSupplier condition) {
        Instant deadline = Instant.now().plus(PATIENCE);
        while (!condition.getAsBoolean()) {
            if (Instant.now().isAfter(deadline)) {
                throw new AssertionError("Gave up waiting after " + PATIENCE);
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
        }
    }
}
