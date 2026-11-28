package io.github.joaccog.spoticraft.infra.sources;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.source.SourceChanged;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackTags;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import io.github.joaccog.spoticraft.core.playback.AudioFile;
import io.github.joaccog.spoticraft.infra.storage.LibraryDatabase;
import io.github.joaccog.spoticraft.infra.tags.TagReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ImportedMusicTest {
    @TempDir
    Path folder;

    private final ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {
        throw new AssertionError("A handler failed on " + event, failure);
    });
    private final List<SourceChanged> changes = new ArrayList<>();
    private Path library;
    private Path copies;
    private LibraryDatabase database;
    private ImportedMusic imported;

    @BeforeEach
    void open() throws IOException {
        library = Files.createDirectories(folder.resolve("library"));
        copies = library.resolve("imported");
        database = new LibraryDatabase(() -> library);
        imported = new ImportedMusic(() -> library, new FileHashes(database), new TagReader(), events);
        events.subscribe(SourceChanged.class, Runnable::run, changes::add);
    }

    @AfterEach
    void close() throws IOException {
        database.close();
    }

    @Test
    void findsTheMusicOfTheImportedFolder() throws IOException {
        write(copies.resolve("Song.mp3"), "one");
        write(copies.resolve("Album/02 Second.FLAC"), "two");
        write(copies.resolve("notes.txt"), "three");

        assertThat(imported.rescan()).isEmpty();

        assertThat(imported.tracks())
                .containsExactlyInAnyOrder(
                        new SourceTrack(id("one"), TrackTags.titled("Song")),
                        new SourceTrack(id("two"), TrackTags.titled("02 Second")));
        assertThat(imported.id()).isEqualTo("import");
        assertThat(changes).containsExactly(new SourceChanged("import"));
    }

    @Test
    void hasNoTracksBeforeAnythingIsImported() throws IOException {
        assertThat(imported.rescan()).isEmpty();

        assertThat(imported.tracks()).isEmpty();
        assertThat(changes).isEmpty();
    }

    @Test
    void describesATrackWithTheTagsOfItsFile() throws IOException {
        Files.createDirectories(copies);
        try (InputStream tagged = fixture("tagged-v24.mp3")) {
            Files.copy(tagged, copies.resolve("01.mp3"));
        }

        imported.rescan();

        assertThat(imported.tracks().getFirst().tags())
                .isEqualTo(new TrackTags("Ünïcode Song", List.of("Lena Raine"), "Nether Nights", 2021, 3));
    }

    @Test
    void readsTheCoverInTheFileOfATrack() throws IOException {
        Files.createDirectories(copies);
        try (InputStream covered = fixture("covered.flac")) {
            Files.copy(covered, copies.resolve("Covered.flac"));
        }
        imported.rescan();
        String id = imported.tracks().getFirst().id();

        byte[] png = {(byte) 0x89, 'P', 'N', 'G'};
        assertThat(imported.cover(id))
                .hasValueSatisfying(cover -> assertThat(cover).startsWith(png));
        assertThat(imported.cover("minecraft:records/cat")).isEmpty();
    }

    @Test
    void opensTheAudioOfATrackWithTheFormatOfItsFile() throws IOException {
        write(copies.resolve("Song.Wav"), "one");
        imported.rescan();

        AudioFile file = imported.open(id("one")).orElseThrow();
        try (InputStream content = file.content()) {
            assertThat(file.format()).isEqualTo("wav");
            assertThat(new String(content.readAllBytes(), StandardCharsets.US_ASCII))
                    .isEqualTo("one");
        }
        assertThat(imported.open("minecraft:records/cat")).isEmpty();
    }

    @Test
    void announcesOnlyWhenTheTracksChange() throws IOException {
        write(copies.resolve("Song.mp3"), "one");
        imported.rescan();

        imported.rescan();
        write(copies.resolve("Other.ogg"), "two");
        imported.rescan();

        assertThat(changes).hasSize(2);
        assertThat(imported.tracks()).hasSize(2);
    }

    @Test
    void copiesFilesIntoTheLibrary() throws IOException {
        Path song = write(folder.resolve("Downloads/Song.mp3"), "one");

        assertThat(imported.importFiles(List.of(song))).isEmpty();

        assertThat(copies.resolve("Song.mp3")).hasContent("one");
        assertThat(song).exists();
        assertThat(imported.tracks()).containsExactly(new SourceTrack(id("one"), TrackTags.titled("Song")));
    }

    @Test
    void copiesTheMusicOfAFolderAndTheFoldersInsideIt() throws IOException {
        Path album = folder.resolve("Downloads/Album");
        write(album.resolve("01 One.mp3"), "one");
        write(album.resolve("Disc 2/02 Two.flac"), "two");
        write(album.resolve("cover.jpg"), "three");
        Path empty = Files.createDirectories(folder.resolve("Downloads/Empty"));

        assertThat(imported.importFiles(List.of(album, empty)))
                .containsExactly(empty + ": no music files Spoticraft can play");

        assertThat(copies.resolve("01 One.mp3")).hasContent("one");
        assertThat(copies.resolve("02 Two.flac")).hasContent("two");
        assertThat(imported.tracks()).hasSize(2);
    }

    @Test
    void leavesOutFilesItCannotPlayOrAlreadyHas() throws IOException {
        Path song = write(folder.resolve("Downloads/Song.mp3"), "one");
        Path again = write(folder.resolve("Elsewhere/Song again.mp3"), "one");
        Path notes = write(folder.resolve("Downloads/notes.txt"), "two");
        imported.importFiles(List.of(song));

        assertThat(imported.importFiles(List.of(again, notes)))
                .containsExactly(notes + ": not a music file Spoticraft can play");

        try (Stream<Path> files = Files.list(copies)) {
            assertThat(files).containsExactly(copies.resolve("Song.mp3"));
        }
    }

    @Test
    void namesACopyApartFromAnotherFileWithTheSameName() throws IOException {
        Path first = write(folder.resolve("A/Song.mp3"), "one");
        Path second = write(folder.resolve("B/Song.mp3"), "two");

        imported.importFiles(List.of(first, second));

        assertThat(copies.resolve("Song.mp3")).hasContent("one");
        assertThat(copies.resolve("Song (2).mp3")).hasContent("two");
    }

    @Test
    void deletesTheCopyOfATrackAndLeavesTheOriginal() throws IOException {
        Path song = write(folder.resolve("Downloads/Song.mp3"), "one");
        imported.importFiles(List.of(song));

        assertThat(imported.remove(id("one"))).isTrue();
        assertThat(imported.remove(id("two"))).isFalse();

        assertThat(copies.resolve("Song.mp3")).doesNotExist();
        assertThat(song).exists();
        assertThat(imported.tracks()).isEmpty();
    }

    private static InputStream fixture(String name) {
        return Objects.requireNonNull(ImportedMusicTest.class.getResourceAsStream("/audio/" + name), name);
    }

    private static Path write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content, StandardCharsets.US_ASCII);
    }

    private static String id(String content) throws IOException {
        Path file = Files.createTempFile("hash", ".bin");
        try {
            Files.writeString(file, content, StandardCharsets.US_ASCII);
            return "import:sha256/" + FileHashes.hash(file);
        } finally {
            Files.delete(file);
        }
    }
}
