package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

class PlayedAgoTest {
    private static final Instant NOW = Instant.parse("2026-11-14T22:00:00Z");

    @Test
    void saysJustNowWithinAMinute() {
        assertThat(key(Duration.ofSeconds(59))).isEqualTo("spoticraft.player.played.now");
    }

    @Test
    void countsMinutesWithinAnHour() {
        assertThat(key(Duration.ofMinutes(5))).isEqualTo("spoticraft.player.played.minutes");
        assertThat(args(Duration.ofMinutes(5))).containsExactly(5L);
    }

    @Test
    void countsHoursWithinADay() {
        assertThat(key(Duration.ofHours(3))).isEqualTo("spoticraft.player.played.hours");
        assertThat(args(Duration.ofHours(3))).containsExactly(3L);
    }

    @Test
    void saysYesterdayOnTheDayBefore() {
        assertThat(key(Duration.ofHours(30))).isEqualTo("spoticraft.player.played.yesterday");
    }

    @Test
    void countsDaysAfterThat() {
        assertThat(key(Duration.ofDays(4))).isEqualTo("spoticraft.player.played.days");
        assertThat(args(Duration.ofDays(4))).containsExactly(4L);
    }

    private static String key(Duration ago) {
        return contents(ago).getKey();
    }

    private static Object[] args(Duration ago) {
        return contents(ago).getArgs();
    }

    private static TranslatableContents contents(Duration ago) {
        Component said = PlayedAgo.of(NOW.minus(ago), NOW);
        return (TranslatableContents) said.getContents();
    }
}
