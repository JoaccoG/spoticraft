package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class SeekBarTest {
    @Test
    void showsMinutesAndSeconds() {
        assertThat(SeekBar.time(Duration.ZERO)).isEqualTo("0:00");
        assertThat(SeekBar.time(Duration.ofMillis(65_999))).isEqualTo("1:05");
        assertThat(SeekBar.time(Duration.ofMinutes(14).plusSeconds(3))).isEqualTo("14:03");
    }

    @Test
    void putsTheHoursInFrontOnceThereAreAny() {
        assertThat(SeekBar.time(Duration.ofHours(1).plusMinutes(2).plusSeconds(9)))
                .isEqualTo("1:02:09");
    }
}
