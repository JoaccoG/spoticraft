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
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Decodes tones made for these tests with ffmpeg: one second of 16-bit stereo at 44.1 kHz with 440 Hz on the left and
 * 880 Hz on the right, half a second of 24-bit 440 Hz mono at 22.05 kHz, and four seconds of mono at 11.025 kHz that
 * sweeps up from 200 Hz, with a seek table that points to every fourth frame. All have an amplitude of 1/8.
 */
class FlacDecoderTest {
    private final FlacDecoder decoder = new FlacDecoder();

    @Test
    void decodesFlac() {
        assertThat(decoder.format()).isEqualTo("flac");
    }

    @Test
    void decodesEveryFrameOfAStereoTrack() throws IOException {
        try (PcmSource source = decoder.decode(fixture("tone-440-880.flac"))) {
            assertThat(source.format()).isEqualTo(new AudioFormat(44100, 2));

            float[] samples = readAll(source, 1000);

            assertThat(samples).hasSize(44100 * 2);
            assertThat(frequency(samples, 2, 0, 44100)).isCloseTo(440, within(5.0));
            assertThat(frequency(samples, 2, 1, 44100)).isCloseTo(880, within(5.0));
            assertThat(peak(samples)).isCloseTo(0.125f, within(0.01f));
        }
    }

    @Test
    void decodesA24BitMonoTrack() throws IOException {
        try (PcmSource source = decoder.decode(fixture("tone-440-mono-24.flac"))) {
            assertThat(source.format()).isEqualTo(new AudioFormat(22050, 1));

            float[] samples = readAll(source, 333);

            assertThat(samples).hasSize(11025);
            assertThat(frequency(samples, 1, 0, 22050)).isCloseTo(440, within(5.0));
            assertThat(peak(samples)).isCloseTo(0.125f, within(0.01f));
        }
    }

    @Test
    void knowsTheLengthBeforeDecoding() throws IOException {
        for (String name : List.of("tone-440-880.flac", "tone-440-mono-24.flac", "sweep-mono.flac")) {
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
        try (PcmSource source = decoder.decode(fixture("sweep-mono.flac"))) {
            whole = readAll(source, 4096);
        }
        for (int frame : List.of(0, 100, 1024, 7_000, 22_050, 30_001, 44_000)) {
            try (PcmSource source = decoder.decode(fixture("sweep-mono.flac"))) {
                source.skip(frame);

                assertThat(readAll(source, 4096))
                        .as("after skipping %d frames", frame)
                        .containsExactly(Arrays.copyOfRange(whole, frame, whole.length));
            }
        }
    }

    @Test
    void skipsAgainFromWhereItIs() throws IOException {
        float[] whole;
        try (PcmSource source = decoder.decode(fixture("sweep-mono.flac"))) {
            whole = readAll(source, 4096);
        }
        try (PcmSource source = decoder.decode(fixture("sweep-mono.flac"))) {
            source.skip(5_000);
            source.read(new float[500], 0, 500);
            source.skip(20_000);

            float[] next = new float[10];
            source.read(next, 0, 10);

            assertThat(next).containsExactly(Arrays.copyOfRange(whole, 25_500, 25_510));
        }
    }

    @Test
    void skipsNoFurtherThanTheEnd() throws IOException {
        try (PcmSource source = decoder.decode(fixture("sweep-mono.flac"))) {
            source.skip(10_000_000);

            assertThat(source.read(new float[10], 0, 10)).isEqualTo(-1);
        }
    }

    @Test
    void readsTheSameAudioWhateverTheReadSize() throws IOException {
        float[] small;
        float[] large;
        try (PcmSource source = decoder.decode(fixture("tone-440-880.flac"))) {
            small = readAll(source, 2);
        }
        try (PcmSource source = decoder.decode(fixture("tone-440-880.flac"))) {
            large = readAll(source, 1 << 16);
        }

        assertThat(small).containsExactly(large);
    }

    @Test
    void decodesAFileThatStartsWithAnId3Tag() throws IOException {
        float[] plain;
        try (PcmSource source = decoder.decode(fixture("tone-440-mono-24.flac"))) {
            plain = readAll(source, 4096);
        }
        ByteArrayOutputStream tagged = new ByteArrayOutputStream();
        tagged.write(new byte[] {'I', 'D', '3', 4, 0, 0, 0, 0, 0, 20});
        tagged.write(new byte[20]);
        tagged.write(fixture("tone-440-mono-24.flac").readAllBytes());

        try (PcmSource source = decoder.decode(new ByteArrayInputStream(tagged.toByteArray()))) {
            assertThat(readAll(source, 4096)).containsExactly(plain);
        }
    }

    @Test
    void closesTheFile() throws IOException {
        boolean[] closed = {false};
        InputStream content =
                new ByteArrayInputStream(fixture("tone-440-mono-24.flac").readAllBytes()) {
                    @Override
                    public void close() {
                        closed[0] = true;
                    }
                };

        decoder.decode(content).close();

        assertThat(closed[0]).isTrue();
    }

    @Test
    void rejectsAFileThatIsNotFlac() {
        byte[] noise = new byte[10_000];
        Arrays.fill(noise, (byte) 7);

        assertThatThrownBy(() -> decoder.decode(new ByteArrayInputStream(noise)))
                .isInstanceOf(IOException.class)
                .hasMessage("Not a FLAC file");
    }

    @Test
    void rejectsAFileCutInsideItsHeader() throws IOException {
        byte[] start = Arrays.copyOf(fixture("tone-440-880.flac").readAllBytes(), 30);

        assertThatThrownBy(() -> decoder.decode(new ByteArrayInputStream(start)))
                .isInstanceOf(IOException.class)
                .hasMessage("The FLAC file ends before its first frame");
    }
}
