package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.infra.collections.TrackListFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LibraryTrackListTest {
    @TempDir
    Path library;

    @Test
    void keepsTheListInTheLibrary() {
        list().save(List.of("minecraft:records/cat"));

        assertThat(list().load()).containsExactly("minecraft:records/cat");
    }

    @Test
    void startsEmptyBeforeTheFirstSave() {
        assertThat(list().load()).isEmpty();
    }

    @Test
    void startsEmptyAndKeepsAFileItCannotRead() throws IOException {
        Path file = library.resolve("liked.json");
        Files.writeString(file, "not json");

        assertThat(list().load()).isEmpty();
        assertThat(Files.readString(file)).isEqualTo("not json");
    }

    private LibraryTrackList list() {
        return new LibraryTrackList(new TrackListFile(() -> library, "liked.json"));
    }
}
