package io.github.joaccog.spoticraft.core.insights;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class StatsPeriodTest {
    private static final Instant NOW = Instant.parse("2026-11-15T22:00:00Z");

    @Test
    void looksBackAWeekOrAMonth() {
        assertThat(StatsPeriod.WEEK.since(NOW)).isEqualTo(Instant.parse("2026-11-08T22:00:00Z"));
        assertThat(StatsPeriod.MONTH.since(NOW)).isEqualTo(Instant.parse("2026-10-16T22:00:00Z"));
    }

    @Test
    void looksBackToTheFirstListenForAllTime() {
        assertThat(StatsPeriod.ALL_TIME.since(NOW)).isEqualTo(Instant.EPOCH);
    }
}
