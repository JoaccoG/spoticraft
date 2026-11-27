package io.github.joaccog.spoticraft.infra.sources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MusicFoldersFileTest {
    @TempDir
    Path library;

    @Test
    void hasNoFoldersBeforeTheFirstSave() throws IOException {
        assertThat(new MusicFoldersFile(() -> library).load()).isEmpty();
    }

    @Test
    void keepsTheFoldersInOrderAsAbsolutePaths() throws IOException {
        MusicFoldersFile file = new MusicFoldersFile(() -> library);
        Path music = library.resolve("Music");
        Path soundtracks = library.resolve("Games/../Soundtracks");

        file.save(List.of(music, soundtracks));

        assertThat(file.load())
                .containsExactly(
                        music.toAbsolutePath(), library.resolve("Soundtracks").toAbsolutePath());
        assertThat(Files.readString(library.resolve("music-folders.json"))).contains("\"schemaVersion\": 1");
    }

    @Test
    void rejectsAFileWhoseFoldersAreNotPaths() throws IOException {
        Files.writeString(library.resolve("music-folders.json"), "{\"schemaVersion\": 1, \"folders\": [3]}");

        assertThatThrownBy(() -> new MusicFoldersFile(() -> library).load())
                .isInstanceOf(IOException.class)
                .hasMessageContaining("folders must hold only paths, found 3");
    }
}
