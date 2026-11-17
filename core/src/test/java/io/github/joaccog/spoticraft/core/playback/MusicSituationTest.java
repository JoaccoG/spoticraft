package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.Random;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class MusicSituationTest {
    private final Random random = new Random();

    @RepeatedTest(20)
    void picksASilenceInItsRange() {
        MusicSituation situation = new MusicSituation(Place.Situation.SURVIVAL, 12_000, 24_000, false);

        assertThat(situation.nextDelay(random)).isBetween(12_000, 24_000);
        assertThat(situation.cutInDelay(random)).isBetween(0, 6_000);
    }

    @Test
    void keepsAFixedSilence() {
        assertThat(new MusicSituation(Place.Situation.END, 100, 100, false).nextDelay(random))
                .isEqualTo(100);
        assertThat(new MusicSituation(Place.Situation.DRAGON_FIGHT, 0, 0, true).cutInDelay(random))
                .isZero();
    }

    @Test
    void refusesARangeThatEndsBeforeItStarts() {
        assertThatThrownBy(() -> new MusicSituation(Place.Situation.END, 200, 100, false))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
