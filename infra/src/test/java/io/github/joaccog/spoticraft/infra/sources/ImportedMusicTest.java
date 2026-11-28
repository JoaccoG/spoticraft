package io.github.joaccog.spoticraft.infra.sources;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.source.SourceChanged;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackTags;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import io.github.joaccog.spoticraft.core.playback.AudioFile;
import io.github.joaccog.spoticraft.infra.storage.LibraryDatabase;
import io.github.joaccog.spoticraft.infra.tags.Picture;
import io.github.joaccog.spoticraft.infra.tags.TagReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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
    private Path music;
    private LibraryDatabase database;
    private ImportedMusic imported;

    @BeforeEach
    void open() throws IOException {
        library = Files.createDirectories(folder.resolve("library"));
        music = Files.createDirectories(folder.resolve("Music"));
        database = new LibraryDatabase(() -> library);
        imported = create();
        events.subscribe(SourceChanged.class, Runnable::run, changes::add);
    }

    @AfterEach
    void close() throws IOException {
        database.close();
    }

    @Test
    void findsTheMusicOfAFolderAndItsSubfolders() throws IOException {
        write(music.resolve("Song.mp3"), "one");
        write(music.resolve("Album/02 Second.FLAC"), "two");
        write(music.resolve("notes.txt"), "three");

        assertThat(imported.addFolder(music)).isEmpty();

        assertThat(imported.tracks())
                .containsExactlyInAnyOrder(
                        new SourceTrack(id("one"), TrackTags.titled("Song")),
                        new SourceTrack(id("two"), TrackTags.titled("02 Second")));
        assertThat(imported.id()).isEqualTo("import");
        assertThat(changes).containsExactly(new SourceChanged("import"));
    }

    @Test
    void describesATrackWithTheTagsOfItsFile() throws IOException {
        Path song = music.resolve("01.mp3");
        try (InputStream tagged = fixture("tagged-v24.mp3")) {
            Files.copy(tagged, song);
        }

        imported.addFolder(music);

        assertThat(imported.tracks().getFirst().tags())
                .isEqualTo(new TrackTags("Ünïcode Song", List.of("Lena Raine"), "Nether Nights", 2021, 3));
    }

    @Test
    void readsTheCoverInTheFileOfATrack() throws IOException {
        try (InputStream covered = fixture("covered.flac")) {
            Files.copy(covered, music.resolve("Covered.flac"));
        }
        imported.addFolder(music);
        String id = imported.tracks().getFirst().id();

        assertThat(imported.cover(id)).map(Picture::mimeType).contains("image/png");
        assertThat(imported.cover("minecraft:records/cat")).isEmpty();
    }

    @Test
    void opensTheAudioOfATrackWithTheFormatOfItsFile() throws IOException {
        write(music.resolve("Song.Wav"), "one");
        imported.addFolder(music);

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
        write(music.resolve("Song.mp3"), "one");
        imported.addFolder(music);

        imported.rescan();
        write(music.resolve("Other.ogg"), "two");
        imported.rescan();

        assertThat(changes).hasSize(2);
        assertThat(imported.tracks()).hasSize(2);
    }

    @Test
    void makesOneTrackOfTheSameSongFoundTwice() throws IOException {
        write(music.resolve("Song.mp3"), "one");
        write(music.resolve("Song copy.mp3"), "one");

        imported.addFolder(music);

        assertThat(imported.tracks()).containsExactly(new SourceTrack(id("one"), TrackTags.titled("Song copy")));
    }

    @Test
    void remembersTheFoldersForTheNextStart() throws IOException {
        write(music.resolve("Song.mp3"), "one");
        imported.addFolder(music);

        ImportedMusic next = create();
        next.load();
        next.rescan();

        assertThat(next.folders()).containsExactly(music.toAbsolutePath());
        assertThat(next.tracks()).extracting(SourceTrack::id).containsExactly(id("one"));
    }

    @Test
    void stopsReadingAFolderAndLeavesItsFiles() throws IOException {
        Path song = write(music.resolve("Song.mp3"), "one");
        imported.addFolder(music);

        imported.removeFolder(music);

        assertThat(imported.folders()).isEmpty();
        assertThat(imported.tracks()).isEmpty();
        assertThat(song).exists();
    }

    @Test
    void tellsAFolderThatIsMissing() throws IOException {
        assertThat(imported.addFolder(folder.resolve("Gone")))
                .containsExactly(folder.resolve("Gone").toAbsolutePath() + ": the folder is missing");
    }

    @Test
    void copiesFilesIntoTheLibrary() throws IOException {
        Path song = write(folder.resolve("Downloads/Song.mp3"), "one");

        assertThat(imported.importFiles(List.of(song))).isEmpty();

        assertThat(library.resolve("imported/Song.mp3")).hasContent("one");
        assertThat(imported.tracks()).containsExactly(new SourceTrack(id("one"), TrackTags.titled("Song")));
        assertThat(imported.isCopy(id("one"))).isTrue();
    }

    @Test
    void leavesOutFilesItCannotPlayOrAlreadyHas() throws IOException {
        Path song = write(folder.resolve("Downloads/Song.mp3"), "one");
        Path again = write(folder.resolve("Elsewhere/Song again.mp3"), "one");
        Path notes = write(folder.resolve("Downloads/notes.txt"), "two");
        imported.importFiles(List.of(song));

        assertThat(imported.importFiles(List.of(again, notes)))
                .containsExactly(notes + ": not a music file Spoticraft can play");

        try (var copies = Files.list(library.resolve("imported"))) {
            assertThat(copies).containsExactly(library.resolve("imported/Song.mp3"));
        }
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

        assertThat(library.resolve("imported/01 One.mp3")).hasContent("one");
        assertThat(library.resolve("imported/02 Two.flac")).hasContent("two");
        assertThat(imported.tracks()).hasSize(2);
    }

    @Test
    void namesACopyApartFromAnotherFileWithTheSameName() throws IOException {
        Path first = write(folder.resolve("A/Song.mp3"), "one");
        Path second = write(folder.resolve("B/Song.mp3"), "two");

        imported.importFiles(List.of(first, second));

        assertThat(library.resolve("imported/Song.mp3")).hasContent("one");
        assertThat(library.resolve("imported/Song (2).mp3")).hasContent("two");
    }

    @Test
    void deletesTheCopyOfATrackAndLeavesTheFilesOfFolders() throws IOException {
        Path song = write(folder.resolve("Downloads/Song.mp3"), "one");
        write(music.resolve("Other.mp3"), "two");
        imported.importFiles(List.of(song));
        imported.addFolder(music);

        assertThat(imported.remove(id("one"))).isTrue();
        assertThat(imported.remove(id("two"))).isFalse();

        assertThat(library.resolve("imported/Song.mp3")).doesNotExist();
        assertThat(song).exists();
        assertThat(imported.tracks()).extracting(SourceTrack::id).containsExactly(id("two"));
    }

    private static InputStream fixture(String name) {
        return Objects.requireNonNull(ImportedMusicTest.class.getResourceAsStream("/audio/" + name), name);
    }

    private ImportedMusic create() {
        return new ImportedMusic(
                () -> library, new FileHashes(database), new MusicFoldersFile(() -> library), new TagReader(), events);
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
