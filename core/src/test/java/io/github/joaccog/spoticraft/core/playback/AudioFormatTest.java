package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class AudioFormatTest {
    private static final AudioFormat CD = new AudioFormat(44100, 2);

    @Test
    void countsTheWholeFramesInADuration() {
        assertThat(CD.frames(Duration.ofSeconds(2))).isEqualTo(88_200);
        assertThat(CD.frames(Duration.ofMillis(1))).isEqualTo(44);
    }

    @Test
    void givesBackTheSameFramesFromTheirDuration() {
        for (long frames : new long[] {0, 1, 99, 44_100, 12_345_678}) {
            assertThat(CD.frames(CD.duration(frames))).as("%d frames", frames).isEqualTo(frames);
        }
    }
}
