package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class PcmSourceTest {
    private static final AudioFormat STEREO = new AudioFormat(44100, 2);

    @Test
    void knowsNoLengthByDefault() {
        PcmSource silence = new PcmSource() {
            @Override
            public AudioFormat format() {
                return STEREO;
            }

            @Override
            public int read(float[] samples, int offset, int length) {
                return -1;
            }

            @Override
            public void close() {}
        };

        assertThat(silence.length()).isEmpty();
    }

    @Test
    void skipsByDecodingTheFramesInBetween() throws IOException {
        RampSource source = new RampSource(STEREO, 100_000);

        source.skip(10_000);

        float[] next = new float[2];
        assertThat(source.read(next, 0, 2)).isEqualTo(2);
        assertThat(next).containsExactly(20_000, 20_001);
    }

    @Test
    void stopsSkippingAtTheEnd() throws IOException {
        RampSource source = new RampSource(STEREO, 100);

        source.skip(1_000_000);

        assertThat(source.read(new float[2], 0, 2)).isEqualTo(-1);
    }
}
