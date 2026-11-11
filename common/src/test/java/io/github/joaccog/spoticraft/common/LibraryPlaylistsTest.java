package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistOrder;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import io.github.joaccog.spoticraft.infra.collections.PlaylistFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LibraryPlaylistsTest {
    private static final Playlist NETHER = new Playlist(
            "nether", "Nether", Instant.parse("2026-11-08T22:00:00Z"), List.of("minecraft:records/pigstep"));

    @TempDir
    Path library;

    @Test
    void keepsThePlaylistsInTheLibrary() {
        playlists().save(NETHER);

        assertThat(playlists().load()).containsExactly(NETHER);
    }

    @Test
    void leavesOutAPlaylistItCannotRead() throws IOException {
        playlists().save(NETHER);
        Files.writeString(library.resolve("playlists/broken.json"), "not json");

        assertThat(playlists().load()).containsExactly(NETHER);
    }

    @Test
    void listsTheNewestFirstWhenTheOrderCannotBeRead() throws IOException {
        Files.writeString(library.resolve("playlists.json"), "{\"schemaVersion\": 1, \"sort\": 3}");

        assertThat(playlists().loadOrder()).isEqualTo(PlaylistOrder.DEFAULT);
    }

    @Test
    void keepsTheOrder() {
        PlaylistOrder order = new PlaylistOrder(PlaylistSort.NAME, List.of("nether"));

        playlists().saveOrder(order);

        assertThat(playlists().loadOrder()).isEqualTo(order);
    }

    private LibraryPlaylists playlists() {
        return new LibraryPlaylists(new PlaylistFiles(() -> library));
    }
}
