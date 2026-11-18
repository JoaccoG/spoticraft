package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

class SilenceTextTest {
    @Test
    void saysThereIsNoneWhenTheMusicStartsAtOnce() {
        assertThat(contents(0, 0).getKey()).isEqualTo("spoticraft.player.silence.none");
    }

    @Test
    void countsSecondsUnderAMinute() {
        assertThat(contents(20, 600).getKey()).isEqualTo("spoticraft.player.silence.seconds_range");
        assertThat(contents(20, 600).getArgs()).containsExactly(1, 30);
        assertThat(contents(100, 100).getKey()).isEqualTo("spoticraft.player.silence.seconds");
        assertThat(contents(100, 100).getArgs()).containsExactly(5);
    }

    @Test
    void countsMinutesFromAMinute() {
        assertThat(contents(12000, 24000).getKey()).isEqualTo("spoticraft.player.silence.minutes_range");
        assertThat(contents(12000, 24000).getArgs()).containsExactly(10, 20);
        assertThat(contents(12000, 12000).getArgs()).containsExactly(10);
    }

    private static TranslatableContents contents(int minDelay, int maxDelay) {
        return (TranslatableContents) SilenceText.of(minDelay, maxDelay).getContents();
    }
}
