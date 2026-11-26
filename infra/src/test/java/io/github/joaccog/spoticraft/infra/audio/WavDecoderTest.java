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
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Reads tones made for these tests with ffmpeg: half a second of 16-bit stereo at 44.1 kHz with 440 Hz on the left and
 * 880 Hz on the right, and a quarter second of 440 Hz mono at 22.05 kHz in 8, 24 and 32 bits and in float. All have
 * an amplitude of 1/8.
 */
class WavDecoderTest {
    private static final List<String> MONO =
            List.of("tone-440-mono-8.wav", "tone-440-mono-24.wav", "tone-440-mono-32.wav", "tone-440-mono-float.wav");

    private final WavDecoder decoder = new WavDecoder();

    @Test
    void readsWav() {
        assertThat(decoder.format()).isEqualTo("wav");
    }

    @Test
    void readsEveryFrameOfAStereoFile() throws IOException {
        try (PcmSource source = decoder.decode(fixture("tone-440-880.wav"))) {
            assertThat(source.format()).isEqualTo(new AudioFormat(44100, 2));

            float[] samples = readAll(source, 1000);

            assertThat(samples).hasSize(22050 * 2);
            assertThat(frequency(samples, 2, 0, 44100)).isCloseTo(440, within(5.0));
            assertThat(frequency(samples, 2, 1, 44100)).isCloseTo(880, within(5.0));
            assertThat(peak(samples)).isCloseTo(0.125f, within(0.01f));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"tone-440-mono-8.wav", "tone-440-mono-24.wav", "tone-440-mono-32.wav"})
    void readsEverySampleSize(String name) throws IOException {
        try (PcmSource source = decoder.decode(fixture(name))) {
            assertThat(source.format()).isEqualTo(new AudioFormat(22050, 1));

            float[] samples = readAll(source, 333);

            assertThat(samples).hasSize(5513);
            assertThat(frequency(samples, 1, 0, 22050)).isCloseTo(440, within(5.0));
            assertThat(peak(samples)).isCloseTo(0.125f, within(0.01f));
        }
    }

    @Test
    void readsTheSameSamplesWhateverTheirEncoding() throws IOException {
        float[] floats;
        try (PcmSource source = decoder.decode(fixture("tone-440-mono-float.wav"))) {
            floats = readAll(source, 4096);
        }
        for (String name : MONO) {
            try (PcmSource source = decoder.decode(fixture(name))) {
                float tolerance = name.endsWith("-8.wav") ? 1 / 128f : 1e-6f;

                assertThat(readAll(source, 4096)).as(name).containsExactly(floats, within(tolerance));
            }
        }
    }

    @Test
    void knowsTheLengthBeforeReading() throws IOException {
        for (String name : List.of("tone-440-880.wav", "tone-440-mono-8.wav", "tone-440-mono-float.wav")) {
            try (PcmSource source = decoder.decode(fixture(name))) {
                long length = source.length().orElseThrow();

                assertThat(readAll(source, 1000))
                        .as(name)
                        .hasSize((int) length * source.format().channels());
            }
        }
    }

    @Test
    void skipsToTheSameSamplesItWouldRead() throws IOException {
        float[] whole;
        try (PcmSource source = decoder.decode(fixture("tone-440-880.wav"))) {
            whole = readAll(source, 4096);
        }
        for (int frame : List.of(0, 1, 7_000, 22_049)) {
            try (PcmSource source = decoder.decode(fixture("tone-440-880.wav"))) {
                source.skip(frame);

                assertThat(readAll(source, 4096))
                        .as("after skipping %d frames", frame)
                        .containsExactly(Arrays.copyOfRange(whole, frame * 2, whole.length));
            }
        }
    }

    @Test
    void skipsNoFurtherThanTheEnd() throws IOException {
        try (PcmSource source = decoder.decode(fixture("tone-440-mono-24.wav"))) {
            source.skip(10_000_000);

            assertThat(source.read(new float[10], 0, 10)).isEqualTo(-1);
        }
    }

    @Test
    void readsAFileThatNeverSaysHowLongItIs() throws IOException {
        float[] whole;
        try (PcmSource source = decoder.decode(fixture("tone-440-mono-8.wav"))) {
            whole = readAll(source, 1000);
        }
        byte[] file = fixture("tone-440-mono-8.wav").readAllBytes();
        int sizeAt = indexOf(file, "data") + 4;
        Arrays.fill(file, sizeAt, sizeAt + 4, (byte) 0xFF);

        try (PcmSource source = decoder.decode(new ByteArrayInputStream(file))) {
            assertThat(source.length()).isEmpty();
            assertThat(readAll(source, 1000)).startsWith(whole);
        }
    }

    @Test
    void closesTheFile() throws IOException {
        boolean[] closed = {false};
        InputStream content =
                new ByteArrayInputStream(fixture("tone-440-mono-8.wav").readAllBytes()) {
                    @Override
                    public void close() {
                        closed[0] = true;
                    }
                };

        decoder.decode(content).close();

        assertThat(closed[0]).isTrue();
    }

    @Test
    void rejectsAFileThatIsNotWav() {
        byte[] noise = new byte[100];
        Arrays.fill(noise, (byte) 7);

        assertThatThrownBy(() -> decoder.decode(new ByteArrayInputStream(noise)))
                .isInstanceOf(IOException.class)
                .hasMessage("Not a WAV file");
    }

    @Test
    void rejectsAFileCutInsideItsHeader() throws IOException {
        byte[] start = Arrays.copyOf(fixture("tone-440-880.wav").readAllBytes(), 30);

        assertThatThrownBy(() -> decoder.decode(new ByteArrayInputStream(start)))
                .isInstanceOf(IOException.class)
                .hasMessage("The WAV file ends before its samples");
    }

    @Test
    void rejectsSamplesItCannotRead() throws IOException {
        byte[] file = fixture("tone-440-880.wav").readAllBytes();
        int tagAt = indexOf(file, "fmt ") + 8;
        file[tagAt] = 2;

        assertThatThrownBy(() -> decoder.decode(new ByteArrayInputStream(file)))
                .isInstanceOf(IOException.class)
                .hasMessage("Spoticraft cannot read WAV samples of format 2 with 16 bits");
    }

    private static int indexOf(byte[] file, String chunk) {
        byte[] id = chunk.getBytes(StandardCharsets.US_ASCII);
        for (int at = 0; at + id.length <= file.length; at++) {
            if (Arrays.equals(file, at, at + id.length, id, 0, id.length)) {
                return at;
            }
        }
        throw new AssertionError(chunk);
    }
}
