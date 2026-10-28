package io.github.joaccog.spoticraft.core.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FallbackTitleTest {
    @ParameterizedTest
    @CsvSource({
        "minecraft:music/game/clark, Clark",
        "minecraft:records/creator_music_box, Creator Music Box",
        "minecraft:music/game/an_ordinary_day, An Ordinary Day",
        "minecraft:records/11, 11",
        "othermod:boss-fight, Boss Fight",
        "othermod:music/__odd__name, Odd Name"
    })
    void titlesTheLastPartOfTheId(String trackId, String title) {
        assertThat(FallbackTitle.of(trackId)).isEqualTo(title);
    }
}
