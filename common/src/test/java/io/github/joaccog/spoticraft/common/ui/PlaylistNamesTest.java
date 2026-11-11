package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.collections.Playlist;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlaylistNamesTest {
    @Test
    void suggestsTheFirstNumberWhenThereAreNoPlaylists() {
        assertThat(PlaylistNames.suggested(List.of(), number -> "My playlist #" + number))
                .isEqualTo("My playlist #1");
    }

    @Test
    void suggestsTheFirstNumberNoPlaylistHas() {
        List<Playlist> playlists = List.of(named("My playlist #1"), named("My playlist #3"), named("Nether"));

        assertThat(PlaylistNames.suggested(playlists, number -> "My playlist #" + number))
                .isEqualTo("My playlist #2");
    }

    private static Playlist named(String name) {
        return new Playlist(name, name, Instant.EPOCH, List.of());
    }
}
