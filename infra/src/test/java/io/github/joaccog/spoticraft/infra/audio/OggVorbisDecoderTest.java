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
 * on the right, and half a second of 440 Hz mono at 22.05 kHz. Both have an amplitude of 1/8.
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
        for (String name : List.of("tone-440-880.ogg", "tone-440-mono.ogg")) {
            try (PcmSource source = decoder.decode(fixture(name))) {
                long length = source.length().orElseThrow();

                assertThat(readAll(source, 1000))
                        .as(name)
                        .hasSize((int) length * source.format().channels());
            }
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
