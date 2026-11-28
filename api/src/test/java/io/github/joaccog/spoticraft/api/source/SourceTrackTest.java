package io.github.joaccog.spoticraft.api.source;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SourceTrackTest {
    @ParameterizedTest
    @ValueSource(
            strings = {
                "minecraft:music/game/clark",
                "minecraft:records/11",
                "othermod:music/boss_fight-2",
                "import:sha256/9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"
            })
    void acceptsTrackIds(String id) {
        assertThatCode(() -> new SourceTrack(id)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "clark", "minecraft:", ":music/game/clark", "Minecraft:music/game/clark", "a:b c"})
    void rejectsAnythingElse(String id) {
        assertThatThrownBy(() -> new SourceTrack(id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Not a track ID: " + id);
    }

    @Test
    void hasNoTagsUnlessItsSourceGivesThem() {
        assertThat(new SourceTrack("minecraft:records/cat").tags()).isEqualTo(TrackTags.NONE);
        assertThat(new SourceTrack("minecraft:records/cat", TrackTags.titled("Cat"))
                        .tags()
                        .title())
                .isEqualTo("Cat");
    }
}
