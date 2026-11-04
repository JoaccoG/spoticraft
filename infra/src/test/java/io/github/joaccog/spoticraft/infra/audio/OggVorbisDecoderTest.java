package io.github.joaccog.spoticraft.infra.audio;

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
import java.util.Objects;
import org.junit.jupiter.api.Test;

/**
 * Decodes tones made for these tests with ffmpeg: one second of stereo at 44.1 kHz with 440 Hz on the left and 880 Hz
 * on the right, half a second of 440 Hz mono at 22.05 kHz, and eight seconds of mono at 22.05 kHz that sweeps up from
 * 200 Hz in pages of a quarter second. All have an amplitude of 1/8.
 */
class OggVorbisDecoderTest {
    private final OggVorbisDecoder decoder = new OggVorbisDecoder();

    @Test
    void decodesOggVorbis() {
        assertThat(decoder.format()).isEqualTo("ogg");
    }

    @Test
    void decodesEveryFrameOfAStereoTrack() throws IOException {
        try (PcmSource source = decoder.decode(fixture("tone-440-880.ogg"))) {
            assertThat(source.format()).isEqualTo(new AudioFormat(44100, 2));

            float[] samples = readAll(source, 1000);

            assertThat(samples).hasSize(44100 * 2);
            assertThat(frequency(samples, 2, 0, 44100)).isCloseTo(440, within(5.0));
            assertThat(frequency(samples, 2, 1, 44100)).isCloseTo(880, within(5.0));
            assertThat(peak(samples)).isCloseTo(0.125f, within(0.02f));
        }
    }

    @Test
    void decodesAMonoTrack() throws IOException {
        try (PcmSource source = decoder.decode(fixture("tone-440-mono.ogg"))) {
            assertThat(source.format()).isEqualTo(new AudioFormat(22050, 1));

            float[] samples = readAll(source, 333);

            assertThat(samples).hasSize(11025);
            assertThat(frequency(samples, 1, 0, 22050)).isCloseTo(440, within(5.0));
        }
    }

    @Test
    void knowsTheLengthBeforeDecoding() throws IOException {
        for (String name : List.of("tone-440-880.ogg", "tone-440-mono.ogg", "sweep-mono.ogg")) {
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
        try (PcmSource source = decoder.decode(fixture("sweep-mono.ogg"))) {
            whole = readAll(source, 4096);
        }
        for (int frame : List.of(0, 100, 30_000, 88_200, 100_001, 176_000)) {
            try (PcmSource source = decoder.decode(fixture("sweep-mono.ogg"))) {
                source.skip(frame);

                float[] rest = readAll(source, 4096);

                assertThat(rest).as("after skipping %d frames", frame).hasSize(whole.length - frame);
                for (int i = 0; i < rest.length; i++) {
                    assertThat(rest[i]).as("frame %d", frame + i).isCloseTo(whole[frame + i], within(1e-6f));
                }
            }
        }
    }

    @Test
    void skipsAgainFromWhereItIs() throws IOException {
        float[] whole;
        try (PcmSource source = decoder.decode(fixture("sweep-mono.ogg"))) {
            whole = readAll(source, 4096);
        }
        try (PcmSource source = decoder.decode(fixture("sweep-mono.ogg"))) {
            source.skip(20_000);
            source.read(new float[500], 0, 500);
            source.skip(60_000);

            float[] next = new float[10];
            source.read(next, 0, 10);

            assertThat(next).containsExactly(Arrays.copyOfRange(whole, 80_500, 80_510), within(1e-6f));
        }
    }

    @Test
    void skipsNoFurtherThanTheEnd() throws IOException {
        try (PcmSource source = decoder.decode(fixture("sweep-mono.ogg"))) {
            source.skip(10_000_000);

            assertThat(source.read(new float[10], 0, 10)).isEqualTo(-1);
        }
    }

    @Test
    void readsTheSameAudioWhateverTheReadSize() throws IOException {
        float[] small;
        float[] large;
        try (PcmSource source = decoder.decode(fixture("tone-440-880.ogg"))) {
            small = readAll(source, 2);
        }
        try (PcmSource source = decoder.decode(fixture("tone-440-880.ogg"))) {
            large = readAll(source, 1 << 16);
        }

        assertThat(small).containsExactly(large);
    }

    @Test
    void closesTheFile() throws IOException {
        boolean[] closed = {false};
        InputStream content =
                new ByteArrayInputStream(fixture("tone-440-mono.ogg").readAllBytes()) {
                    @Override
                    public void close() {
                        closed[0] = true;
                    }
                };

        decoder.decode(content).close();

        assertThat(closed[0]).isTrue();
    }

    @Test
    void rejectsAFileThatIsNotOgg() {
        byte[] noise = new byte[10_000];
        Arrays.fill(noise, (byte) 7);

        assertThatThrownBy(() -> decoder.decode(new ByteArrayInputStream(noise)))
                .isInstanceOf(IOException.class)
                .hasMessage("Not an Ogg stream");
    }

    @Test
    void rejectsAFileCutInsideItsHeaders() throws IOException {
        byte[] start = Arrays.copyOf(fixture("tone-440-880.ogg").readAllBytes(), 100);

        assertThatThrownBy(() -> decoder.decode(new ByteArrayInputStream(start)))
                .isInstanceOf(IOException.class)
                .hasMessage("The Vorbis headers end early");
    }

    private static InputStream fixture(String name) {
        return Objects.requireNonNull(OggVorbisDecoderTest.class.getResourceAsStream("/audio/" + name), name);
    }

    private static float[] readAll(PcmSource source, int readSize) throws IOException {
        float[] all = new float[1 << 18];
        int total = 0;
        int read;
        while ((read = source.read(all, total, Math.min(readSize, all.length - total))) > 0) {
            total += read;
        }
        return Arrays.copyOf(all, total);
    }

    /** Estimates the frequency of one channel by counting the times it rises through zero. */
    private static double frequency(float[] samples, int channels, int channel, int sampleRate) {
        int frames = samples.length / channels;
        int rises = 0;
        for (int frame = 1; frame < frames; frame++) {
            float before = samples[(frame - 1) * channels + channel];
            float now = samples[frame * channels + channel];
            if (before < 0 && now >= 0) {
                rises++;
            }
        }
        return rises * (double) sampleRate / frames;
    }

    private static float peak(float[] samples) {
        float peak = 0;
        for (float sample : samples) {
            peak = Math.max(peak, Math.abs(sample));
        }
        return peak;
    }
}
