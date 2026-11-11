package io.github.joaccog.spoticraft.infra.collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistOrder;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlaylistFilesTest {
    private static final String ID = "0f6a6c4e-4d1a-4a8e-9a57-8d0b2b1f3c21";
    private static final Instant MADE = Instant.parse("2026-11-08T22:12:41Z");
    private static final Playlist NETHER = new Playlist(
            ID,
            "Nether",
            MADE,
            List.of("minecraft:records/pigstep", "minecraft:music/game/nether/crimson_forest/chrysopoeia"));

    @TempDir
    Path library;

    private final List<Path> skipped = new ArrayList<>();

    @Test
    void savesEachPlaylistInAFileNamedAfterIt() throws IOException {
        files().save(NETHER);

        assertThat(Files.readString(library.resolve("playlists/" + ID + ".json")))
                .isEqualTo("""
                {
                  "schemaVersion": 1,
                  "name": "Nether",
                  "created": "2026-11-08T22:12:41Z",
                  "tracks": [
                    "minecraft:records/pigstep",
                    "minecraft:music/game/nether/crimson_forest/chrysopoeia"
                  ]
                }
                """);
    }

    @Test
    void readsBackEveryPlaylist() throws IOException {
        Playlist building = new Playlist("b", "Building", MADE, List.of());
        files().save(NETHER);
        files().save(building);

        assertThat(files().load((path, problem) -> skipped.add(path))).containsExactlyInAnyOrder(NETHER, building);
    }

    @Test
    void readsNothingBeforeTheFirstPlaylist() throws IOException {
        assertThat(files().load((path, problem) -> skipped.add(path))).isEmpty();
    }

    @Test
    void leavesOutAFileItCannotReadAndKeepsIt() throws IOException {
        files().save(NETHER);
        Path broken = library.resolve("playlists/broken.json");
        Files.writeString(broken, "{\"schemaVersion\": 1, \"name\": \"Broken\"}");

        assertThat(files().load((path, problem) -> skipped.add(path))).containsExactly(NETHER);
        assertThat(skipped).containsExactly(broken);
        assertThat(broken).exists();
    }

    @Test
    void deletesAPlaylistsFile() throws IOException {
        files().save(NETHER);

        files().delete(ID);

        assertThat(library.resolve("playlists/" + ID + ".json")).doesNotExist();
    }

    @Test
    void refusesAnIdThatReachesOutsideTheFolder() {
        assertThatThrownBy(() -> files().delete("../library")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void keepsTheOrderBesideTheFolder() throws IOException {
        PlaylistOrder order = new PlaylistOrder(PlaylistSort.CUSTOM, List.of(ID, "b"));

        files().saveOrder(order);

        assertThat(files().loadOrder()).contains(order);
        assertThat(Files.readString(library.resolve("playlists.json"))).contains("\"sort\": \"custom\"");
    }

    @Test
    void hasNoOrderBeforeTheListenerSetsOne() throws IOException {
        assertThat(files().loadOrder()).isEmpty();
    }

    @Test
    void refusesASortItDoesNotKnow() throws IOException {
        Files.writeString(library.resolve("playlists.json"), "{\"schemaVersion\": 1, \"sort\": \"random\"}");

        assertThatThrownBy(() -> files().loadOrder())
                .isInstanceOf(IOException.class)
                .hasMessageContaining("random");
    }

    private PlaylistFiles files() {
        return new PlaylistFiles(() -> library);
    }
}
