package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

class ListenedTimeTest {
    @Test
    void saysUnderAMinuteForLess() {
        assertThat(contents(Duration.ofSeconds(59)).getKey()).isEqualTo("spoticraft.player.listened.under_minute");
    }

    @Test
    void countsMinutesUnderAnHour() {
        assertThat(contents(Duration.ofMinutes(12).plusSeconds(40)).getKey())
                .isEqualTo("spoticraft.player.listened.minutes");
        assertThat(contents(Duration.ofMinutes(12).plusSeconds(40)).getArgs()).containsExactly(12L);
    }

    @Test
    void countsHoursAndMinutesFromAnHour() {
        assertThat(contents(Duration.ofMinutes(125)).getKey()).isEqualTo("spoticraft.player.listened.hours");
        assertThat(contents(Duration.ofMinutes(125)).getArgs()).containsExactly(2L, 5L);
    }

    private static TranslatableContents contents(Duration listened) {
        return (TranslatableContents) ListenedTime.of(listened).getContents();
    }
}
