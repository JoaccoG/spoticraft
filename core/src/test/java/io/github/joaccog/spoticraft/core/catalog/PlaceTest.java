package io.github.joaccog.spoticraft.core.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlaceTest {
    @ParameterizedTest
    @CsvSource({
        "minecraft:music.menu, MENU",
        "minecraft:music.game, SURVIVAL",
        "minecraft:music.creative, CREATIVE",
        "minecraft:music.under_water, UNDER_WATER",
        "minecraft:music.end, END",
        "minecraft:music.dragon, DRAGON_FIGHT",
        "minecraft:music.credits, CREDITS"
    })
    void recognizesTheSituationsOfTheGame(String soundEvent, Place.Situation situation) {
        assertThat(Place.of(soundEvent)).isEqualTo(situation);
    }

    @ParameterizedTest
    @CsvSource({
        "minecraft:music.overworld.cherry_grove, minecraft:cherry_grove",
        "minecraft:music.nether.soul_sand_valley, minecraft:soul_sand_valley"
    })
    void namesTheBiomeOfABiomeEvent(String soundEvent, String biome) {
        assertThat(Place.of(soundEvent)).isEqualTo(new Place.Biome(biome));
    }

    @Test
    void recognizesMusicDiscsOfAnyNamespace() {
        assertThat(Place.of("minecraft:music_disc.cat")).isEqualTo(new Place.MusicDisc("minecraft:music_disc.cat"));
        assertThat(Place.of("othermod:music_disc.storm")).isEqualTo(new Place.MusicDisc("othermod:music_disc.storm"));
    }

    @Test
    void keepsEventsItDoesNotRecognize() {
        assertThat(Place.of("othermod:music.overworld.glade"))
                .isEqualTo(new Place.Other("othermod:music.overworld.glade"));
        assertThat(Place.of("minecraft:music.overworld.")).isEqualTo(new Place.Other("minecraft:music.overworld."));
        assertThat(Place.of("minecraft:ambient.cave")).isEqualTo(new Place.Other("minecraft:ambient.cave"));
    }

    @Test
    void ordersSituationsThenBiomesThenDiscsThenTheRest() {
        List<Place> places = new ArrayList<>(List.of(
                new Place.Other("othermod:boss"),
                new Place.MusicDisc("minecraft:music_disc.cat"),
                new Place.Biome("minecraft:swamp"),
                Place.Situation.CREATIVE,
                new Place.Biome("minecraft:desert"),
                Place.Situation.MENU));

        places.sort(Place.ORDER);

        assertThat(places)
                .containsExactly(
                        Place.Situation.MENU,
                        Place.Situation.CREATIVE,
                        new Place.Biome("minecraft:desert"),
                        new Place.Biome("minecraft:swamp"),
                        new Place.MusicDisc("minecraft:music_disc.cat"),
                        new Place.Other("othermod:boss"));
    }
}
