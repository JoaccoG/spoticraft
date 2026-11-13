package io.github.joaccog.spoticraft.infra.collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TrackListFileTest {
    @TempDir
    Path library;

    @Test
    void keepsTheIdsInOrder() throws IOException {
        file().save(List.of("minecraft:records/cat", "minecraft:music/game/sweden"));

        assertThat(file().load()).contains(List.of("minecraft:records/cat", "minecraft:music/game/sweden"));
        assertThat(Files.readString(library.resolve("liked.json"))).isEqualTo("""
                {
                  "schemaVersion": 1,
                  "tracks": [
                    "minecraft:records/cat",
                    "minecraft:music/game/sweden"
                  ]
                }
                """);
    }

    @Test
    void hasNothingBeforeTheFirstSave() throws IOException {
        assertThat(file().load()).isEmpty();
    }

    @Test
    void refusesSomethingOtherThanIds() throws IOException {
        Files.writeString(library.resolve("liked.json"), "{\"schemaVersion\": 1, \"tracks\": [3]}");

        assertThatThrownBy(() -> file().load()).isInstanceOf(IOException.class).hasMessageContaining("track IDs");
    }

    private TrackListFile file() {
        return new TrackListFile(() -> library, "liked.json");
    }
}
