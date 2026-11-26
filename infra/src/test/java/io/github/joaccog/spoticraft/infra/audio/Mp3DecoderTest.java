package io.github.joaccog.spoticraft.infra.audio;

import static io.github.joaccog.spoticraft.infra.audio.Pcm.fixture;
import static io.github.joaccog.spoticraft.infra.audio.Pcm.frequency;
import static io.github.joaccog.spoticraft.infra.audio.Pcm.peak;
import static io.github.joaccog.spoticraft.infra.audio.Pcm.readAll;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import io.github.joaccog.spoticraft.core.playback.AudioFormat;
import io.github.joaccog.spoticraft.core.playback.PcmSource;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Decodes tones made for these tests with ffmpeg and LAME: one second of stereo at 44.1 kHz and 128 kb/s with 440 Hz
 * on the left and 880 Hz on the right, half a second of 440 Hz mono at 22.05 kHz, and eight seconds of variable bit
 * rate mono at 22.05 kHz that sweeps up from 200 Hz. All have an amplitude of 1/8. The encoder adds some silence at both ends, so the
 * frequencies are measured in the middle.
 */
class Mp3DecoderTest {
    private final Mp3Decoder decoder = new Mp3Decoder();

    @Test
    void decodesMp3() {
        assertThat(decoder.format()).isEqualTo("mp3");
    }

    @Test
    void decodesAStereoTrack() throws IOException {
        try (PcmSource source = decoder.decode(fixture("tone-440-880.mp3"))) {
            assertThat(source.format()).isEqualTo(new AudioFormat(44100, 2));

            float[] samples = readAll(source, 1000);

            assertThat(samples.length).isBetween(44100 * 2, 48000 * 2);
            float[] middle = Arrays.copyOfRange(samples, 8820 * 2, 35280 * 2);
            assertThat(frequency(middle, 2, 0, 44100)).isCloseTo(440, within(5.0));
            assertThat(frequency(middle, 2, 1, 44100)).isCloseTo(880, within(5.0));
            assertThat(peak(samples)).isCloseTo(0.125f, within(0.02f));
        }
    }

    @Test
    void decodesAMonoTrackOfTheSecondMpegVersion() throws IOException {
        try (PcmSource source = decoder.decode(fixture("tone-440-mono.mp3"))) {
            assertThat(source.format()).isEqualTo(new AudioFormat(22050, 1));

            float[] samples = readAll(source, 333);

            assertThat(samples.length).isBetween(11025, 14000);
            float[] middle = Arrays.copyOfRange(samples, 2205, 8820);
            assertThat(frequency(middle, 1, 0, 22050)).isCloseTo(440, within(5.0));
        }
    }

    @Test
    void knowsTheLengthBeforeDecoding() throws IOException {
        for (String name : List.of("tone-440-880.mp3", "tone-440-mono.mp3", "sweep-mono.mp3")) {
            try (PcmSource source = decoder.decode(fixture(name))) {
                long length = source.length().orElseThrow();

                assertThat(readAll(source, 1000))
                        .as(name)
                        .hasSize((int) length * source.format().channels());
            }
        }
    }

    @Test
    void skipsToTheSameSamplesItWouldDecode() throws IOException {
        float[] whole;
        try (PcmSource source = decoder.decode(fixture("sweep-mono.mp3"))) {
            whole = readAll(source, 4096);
        }
        for (int frame : List.of(0, 100, 30_000, 88_200, 100_001, 176_000)) {
            try (PcmSource source = decoder.decode(fixture("sweep-mono.mp3"))) {
                source.skip(frame);

                float[] rest = readAll(source, 4096);

                assertThat(rest).as("after skipping %d frames", frame).hasSize(whole.length - frame);
                for (int i = 0; i < rest.length; i++) {
                    assertThat(rest[i]).as("frame %d", frame + i).isCloseTo(whole[frame + i], within(1e-3f));
                }
            }
        }
    }

    @Test
    void skipsAgainFromWhereItIs() throws IOException {
        float[] whole;
        try (PcmSource source = decoder.decode(fixture("sweep-mono.mp3"))) {
            whole = readAll(source, 4096);
        }
        try (PcmSource source = decoder.decode(fixture("sweep-mono.mp3"))) {
            source.skip(20_000);
            source.read(new float[500], 0, 500);
            source.skip(60_000);

            float[] next = new float[10];
            source.read(next, 0, 10);

            assertThat(next).containsExactly(Arrays.copyOfRange(whole, 80_500, 80_510), within(1e-3f));
        }
    }

    @Test
    void skipsNoFurtherThanTheEnd() throws IOException {
        try (PcmSource source = decoder.decode(fixture("sweep-mono.mp3"))) {
            source.skip(10_000_000);

            assertThat(source.read(new float[10], 0, 10)).isEqualTo(-1);
        }
    }

    @Test
    void readsTheSameAudioWhateverTheReadSize() throws IOException {
        float[] small;
        float[] large;
        try (PcmSource source = decoder.decode(fixture("tone-440-880.mp3"))) {
            small = readAll(source, 2);
        }
        try (PcmSource source = decoder.decode(fixture("tone-440-880.mp3"))) {
            large = readAll(source, 1 << 16);
        }

        assertThat(small).containsExactly(large);
    }

    @Test
    void closesTheFile() throws IOException {
        boolean[] closed = {false};
        InputStream content =
                new ByteArrayInputStream(fixture("tone-440-mono.mp3").readAllBytes()) {
                    @Override
                    public void close() {
                        closed[0] = true;
                    }
                };

        decoder.decode(content).close();

        assertThat(closed[0]).isTrue();
    }

    @Test
    void rejectsAFileThatIsNotMp3() {
        byte[] noise = new byte[10_000];
        Arrays.fill(noise, (byte) 7);

        assertThatThrownBy(() -> decoder.decode(new ByteArrayInputStream(noise)))
                .isInstanceOf(IOException.class)
                .hasMessage("Not an MP3 file");
    }
}
