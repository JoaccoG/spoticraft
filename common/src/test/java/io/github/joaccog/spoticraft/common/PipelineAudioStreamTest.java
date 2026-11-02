package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.playback.AudioFile;
import io.github.joaccog.spoticraft.core.playback.AudioFormat;
import io.github.joaccog.spoticraft.core.playback.AudioPipeline;
import io.github.joaccog.spoticraft.core.playback.DspChain;
import io.github.joaccog.spoticraft.core.playback.PcmSource;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import io.github.joaccog.spoticraft.core.playback.TrackDecoder;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class PipelineAudioStreamTest {
    private static final float[] SAMPLES = {0f, 0.5f, -0.5f, 1f, -1f, 2f, -2f, 0.25f};

    @Test
    void describesItselfAsSixteenBitPcmInTheTracksShape() throws Exception {
        try (PipelineAudioStream audio = new PipelineAudioStream(stream(new AudioFormat(48000, 2)))) {
            javax.sound.sampled.AudioFormat format = audio.getFormat();

            assertThat(format.getSampleRate()).isEqualTo(48000);
            assertThat(format.getChannels()).isEqualTo(2);
            assertThat(format.getSampleSizeInBits()).isEqualTo(16);
            assertThat(format.getEncoding()).isEqualTo(javax.sound.sampled.AudioFormat.Encoding.PCM_SIGNED);
            assertThat(format.isBigEndian()).isFalse();
        }
    }

    @Test
    void convertsWholeFramesToClampedShortsLikeTheGame() throws Exception {
        try (PipelineAudioStream audio = new PipelineAudioStream(stream(new AudioFormat(44100, 2)))) {
            ByteBuffer first = audio.read(7);
            ByteBuffer rest = audio.read(1000);

            assertThat(first.order()).isEqualTo(ByteOrder.nativeOrder());
            assertThat(first.remaining())
                    .as("one whole stereo frame fits in 7 bytes")
                    .isEqualTo(4);
            assertThat(shorts(first)).containsExactly((short) 0, (short) 16383);
            assertThat(shorts(rest))
                    .containsExactly(
                            (short) -16384, Short.MAX_VALUE, Short.MIN_VALUE, Short.MAX_VALUE, Short.MIN_VALUE, (short)
                                    8191);
        }
    }

    @Test
    void returnsAnEmptyBufferOnceTheTrackIsOver() throws Exception {
        try (PipelineAudioStream audio = new PipelineAudioStream(stream(new AudioFormat(44100, 1)))) {
            audio.read(1000);

            assertThat(audio.read(1000).remaining()).isZero();
        }
    }

    private static PlaybackStream stream(AudioFormat format) throws Exception {
        TrackDecoder decoder = new TrackDecoder() {
            @Override
            public String format() {
                return "test";
            }

            @Override
            public PcmSource decode(InputStream content) {
                return new FixedSource(format);
            }
        };
        AudioPipeline pipeline = new AudioPipeline(
                Set.of(trackId -> Optional.of(new AudioFile("test", new ByteArrayInputStream(new byte[0])))),
                Set.of(decoder),
                new DspChain(Set.of()),
                Executors.newCachedThreadPool(Thread.ofPlatform().daemon().factory()));
        return pipeline.open("minecraft:music/game/sweden").get(5, TimeUnit.SECONDS);
    }

    private static short[] shorts(ByteBuffer buffer) {
        short[] shorts = new short[buffer.remaining() / 2];
        buffer.asShortBuffer().get(shorts);
        return shorts;
    }

    /** Hands out {@link #SAMPLES} once. */
    private static final class FixedSource implements PcmSource {
        private final AudioFormat format;
        private boolean done;

        FixedSource(AudioFormat format) {
            this.format = format;
        }

        @Override
        public AudioFormat format() {
            return format;
        }

        @Override
        public int read(float[] samples, int offset, int length) {
            if (done) {
                return -1;
            }
            done = true;
            System.arraycopy(SAMPLES, 0, samples, offset, SAMPLES.length);
            return SAMPLES.length;
        }

        @Override
        public void close() throws IOException {}
    }
}
