package io.github.joaccog.spoticraft.infra.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.context.PlaceAdjustment;
import io.github.joaccog.spoticraft.core.context.PlaylistUse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GameMusicFileTest {
    private static final Place CHERRY_GROVE = new Place.Biome("minecraft:cherry_grove");

    @TempDir
    Path library;

    @Test
    void keepsThePlaylistAndTheTracksLeftOutOfEachPlace() throws IOException {
        Map<Place, PlaceAdjustment> adjustments = Map.of(
                CHERRY_GROVE,
                PlaceAdjustment.NONE.withPlaylist("p1", PlaylistUse.ONLY),
                Place.Situation.MENU,
                PlaceAdjustment.NONE.leavingOut("minecraft:music/menu/mutation"));

        file().save(adjustments);

        assertThat(file().load()).contains(adjustments);
        assertThat(Files.readString(library.resolve("game_music.json"))).isEqualTo("""
                {
                  "schemaVersion": 1,
                  "places": [
                    {
                      "place": "biome/minecraft:cherry_grove",
                      "playlist": "p1",
                      "use": "only",
                      "left_out": []
                    },
                    {
                      "place": "situation/menu",
                      "left_out": [
                        "minecraft:music/menu/mutation"
                      ]
                    }
                  ]
                }
                """);
    }

    @Test
    void readsEveryKindOfPlace() {
        for (Place place : new Place[] {
            Place.Situation.DRAGON_FIGHT,
            CHERRY_GROVE,
            new Place.MusicDisc("minecraft:music_disc.cat"),
            new Place.Other("othermod:music.forest")
        }) {
            assertThat(PlaceKeys.parse(PlaceKeys.of(place))).isEqualTo(place);
        }
    }

    @Test
    void hasNothingBeforeTheFirstSave() throws IOException {
        assertThat(file().load()).isEmpty();
    }

    @Test
    void refusesAPlaceItDoesNotKnow() throws IOException {
        Files.writeString(
                library.resolve("game_music.json"),
                "{\"schemaVersion\": 1, \"places\": [{\"place\": \"situation/disco\"}]}");

        assertThatThrownBy(() -> file().load()).isInstanceOf(IOException.class).hasMessageContaining("disco");
    }

    private GameMusicFile file() {
        return new GameMusicFile(() -> library);
    }
}
