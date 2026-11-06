package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class AudioPipelineTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final AudioFormat STEREO = new AudioFormat(44100, 2);

    private final Executor worker =
            Executors.newCachedThreadPool(Thread.ofPlatform().daemon().factory());
    private final AtomicBoolean contentClosed = new AtomicBoolean();

    @Test
    void decodesAndProcessesATrackFromTheFirstLocatorThatHasIt() throws Exception {
        AudioLocator empty = trackId -> Optional.empty();
        AudioLocator files = locator(Map.of(SWEDEN, "ogg"));
        AudioStage mark = stage(samples -> samples[0] = 42);
        AudioPipeline pipeline = new AudioPipeline(Set.of(empty, files), Set.of(ramp("ogg", 100)), dsp(mark), worker);

        PlaybackStream stream = open(pipeline, SWEDEN);

        float[] samples = new float[100];
        assertThat(stream.read(samples, 0, 100)).isEqualTo(100);
        assertThat(stream.trackId()).isEqualTo(SWEDEN);
        assertThat(stream.format()).isEqualTo(STEREO);
        assertThat(samples[99]).isEqualTo(99);
        assertThat(samples[0]).as("changed by the DSP").isEqualTo(42);
    }

    @Test
    void opensATrackFromAPosition() throws Exception {
        AudioPipeline pipeline =
                new AudioPipeline(Set.of(locator(Map.of(SWEDEN, "ogg"))), Set.of(ramp("ogg", 1000)), dsp(), worker);

        PlaybackStream stream = pipeline.open(SWEDEN, STEREO.duration(100)).get(5, TimeUnit.SECONDS);

        float[] samples = new float[2];
        assertThat(stream.read(samples, 0, 2)).isEqualTo(2);
        assertThat(samples).containsExactly(200, 201);
        assertThat(stream.start()).isEqualTo(STEREO.duration(100));
        assertThat(stream.length()).contains(STEREO.duration(500));
    }

    @Test
    void opensATrackPastItsEndAsOver() throws Exception {
        AudioPipeline pipeline =
                new AudioPipeline(Set.of(locator(Map.of(SWEDEN, "ogg"))), Set.of(ramp("ogg", 1000)), dsp(), worker);

        PlaybackStream stream = pipeline.open(SWEDEN, Duration.ofMinutes(5)).get(5, TimeUnit.SECONDS);

        assertThat(stream.read(new float[2], 0, 2)).isEqualTo(-1);
        assertThat(stream.start()).isEqualTo(STEREO.duration(500));
    }

    @Test
    void failsWhenNoLocatorHasTheTrack() {
        AudioPipeline pipeline = new AudioPipeline(Set.of(locator(Map.of())), Set.of(ramp("ogg", 10)), dsp(), worker);

        assertFails(pipeline, SWEDEN, "No audio found for " + SWEDEN);
    }

    @Test
    void failsAndClosesTheFileWhenNoDecoderReadsItsFormat() {
        AudioPipeline pipeline =
                new AudioPipeline(Set.of(locator(Map.of(SWEDEN, "flac"))), Set.of(ramp("ogg", 10)), dsp(), worker);

        assertFails(pipeline, SWEDEN, "No decoder reads the format flac of " + SWEDEN);
        assertThat(contentClosed).isTrue();
    }

    @Test
    void failsAndClosesTheFileWhenTheDecoderCannotReadIt() {
        TrackDecoder broken = new TrackDecoder() {
            @Override
            public String format() {
                return "ogg";
            }

            @Override
            public PcmSource decode(InputStream content) throws IOException {
                throw new IOException("Not an Ogg stream");
            }
        };
        AudioPipeline pipeline =
                new AudioPipeline(Set.of(locator(Map.of(SWEDEN, "ogg"))), Set.of(broken), dsp(), worker);

        assertFails(pipeline, SWEDEN, "Not an Ogg stream");
        assertThat(contentClosed).isTrue();
    }

    private static PlaybackStream open(AudioPipeline pipeline, String trackId) throws Exception {
        return pipeline.open(trackId).get(5, TimeUnit.SECONDS);
    }

    private static void assertFails(AudioPipeline pipeline, String trackId, String message) {
        assertThat(pipeline.open(trackId))
                .failsWithin(Duration.ofSeconds(5))
                .withThrowableThat()
                .havingRootCause()
                .isInstanceOf(IOException.class)
                .withMessage(message);
    }

    private AudioLocator locator(Map<String, String> formats) {
        return trackId -> Optional.ofNullable(formats.get(trackId))
                .map(format -> new AudioFile(format, new ByteArrayInputStream(new byte[0]) {
                    @Override
                    public void close() {
                        contentClosed.set(true);
                    }
                }));
    }

    private static TrackDecoder ramp(String format, int samples) {
        return new TrackDecoder() {
            @Override
            public String format() {
                return format;
            }

            @Override
            public PcmSource decode(InputStream content) {
                return new RampSource(STEREO, samples);
            }
        };
    }

    private static DspChain dsp(AudioStage... stages) {
        return new DspChain(Set.of(stages));
    }

    private static AudioStage stage(Consumer<float[]> change) {
        return new AudioStage() {
            @Override
            public int order() {
                return 0;
            }

            @Override
            public Processor start(AudioFormat format) {
                return (samples, count) -> change.accept(samples);
            }
        };
    }
}
