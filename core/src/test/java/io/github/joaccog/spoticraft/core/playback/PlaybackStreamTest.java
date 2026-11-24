package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class PlaybackStreamTest {
    private static final AudioFormat STEREO = new AudioFormat(44100, 2);
    private static final AudioStage.Processor UNCHANGED = (samples, count) -> {};

    @Test
    void handsOverEverySampleInOrder() throws IOException {
        int total = PlaybackStream.CHUNK_FRAMES * 2 * 5 + 6;
        PlaybackStream stream = filling(new RampSource(STEREO, total), UNCHANGED);

        float[] all = readAll(stream, 777 * 2);

        assertThat(all).hasSize(total);
        for (int i = 0; i < total; i++) {
            assertThat(all[i]).isEqualTo(i);
        }
        assertThat(stream.read(new float[2], 0, 2)).isEqualTo(-1);
        assertThat(stream.whenEnded()).isCompleted();
    }

    @Test
    void tellsATrackReadToItsEndFromOneCutShort() throws IOException {
        PlaybackStream whole = filling(new RampSource(STEREO, 10_000), UNCHANGED);
        PlaybackStream cut = filling(new RampSource(STEREO, 10_000), UNCHANGED);

        readAll(whole, 4096);
        cut.read(new float[4096], 0, 4096);
        cut.close();

        assertThat(whole.readToEnd()).isTrue();
        assertThat(cut.readToEnd()).isFalse();
        assertThat(cut.whenEnded()).as("closed").isCompleted();
    }

    @Test
    void runsTheDspOnEverySample() throws IOException {
        PlaybackStream stream = filling(new RampSource(STEREO, 10_000), (samples, count) -> {
            for (int i = 0; i < count; i++) {
                samples[i] = -samples[i];
            }
        });

        float[] all = readAll(stream, 4096);

        assertThat(all).hasSize(10_000);
        assertThat(all[1234]).isEqualTo(-1234);
    }

    @Test
    void reportsADecodingFailureAfterTheAudioBeforeIt() throws IOException {
        PlaybackStream stream = filling(new RampSource(STEREO, 100_000, 50_000), UNCHANGED);
        float[] samples = new float[100_000];
        int read = 0;

        IOException failure = null;
        try {
            int count;
            while ((count = stream.read(samples, read, 4096)) > 0) {
                read += count;
            }
        } catch (IOException e) {
            failure = e;
        }

        assertThat(read).isEqualTo(50_000);
        assertThat(failure).hasMessage("Corrupt frame at 50000");
        assertThat(stream.whenEnded()).isCompletedExceptionally();
    }

    @Test
    void stopsTheAudioThreadAndReadsNothingOnceClosed() throws Exception {
        RampSource source = new RampSource(STEREO, Integer.MAX_VALUE - 1);
        PlaybackStream stream =
                new PlaybackStream("minecraft:music/game/sweden", STEREO, Duration.ZERO, null, Duration.ofSeconds(5));
        CompletableFuture<Void> filling = CompletableFuture.runAsync(() -> stream.fill(source, UNCHANGED));
        assertThat(stream.read(new float[8], 0, 8)).isEqualTo(8);

        stream.close();

        filling.get(5, TimeUnit.SECONDS);
        assertThat(source.closed()).isTrue();
        assertThat(stream.read(new float[8], 0, 8)).isEqualTo(-1);
        assertThat(stream.whenEnded()).isCompleted();
    }

    @Test
    void givesUpWhenTheAudioThreadFallsBehind() {
        PlaybackStream stream =
                new PlaybackStream("minecraft:music/game/sweden", STEREO, Duration.ZERO, null, Duration.ofMillis(50));

        assertThatThrownBy(() -> stream.read(new float[8], 0, 8))
                .isInstanceOf(IOException.class)
                .hasMessage("The audio thread fell behind by more than 50 ms");
        assertThat(stream.whenEnded()).isCompletedExceptionally();
    }

    private static PlaybackStream filling(PcmSource source, AudioStage.Processor dsp) {
        PlaybackStream stream = new PlaybackStream(
                "minecraft:music/game/sweden", source.format(), Duration.ZERO, null, Duration.ofSeconds(5));
        Thread.ofPlatform().daemon().start(() -> stream.fill(source, dsp));
        return stream;
    }

    private static float[] readAll(PlaybackStream stream, int size) throws IOException {
        float[] all = new float[0];
        float[] samples = new float[size];
        int count;
        while ((count = stream.read(samples, 0, size)) > 0) {
            float[] grown = new float[all.length + count];
            System.arraycopy(all, 0, grown, 0, all.length);
            System.arraycopy(samples, 0, grown, all.length, count);
            all = grown;
        }
        return all;
    }
}
