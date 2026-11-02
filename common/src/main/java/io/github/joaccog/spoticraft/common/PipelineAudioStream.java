package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

/**
 * Hands the samples of a {@link PlaybackStream} to the sound engine as 16-bit PCM, in the same shape the game's own Ogg
 * streams use. The engine reads it on its own thread and closes it when the sound stops.
 */
final class PipelineAudioStream implements AudioStream {
    private static final int BYTES_PER_SAMPLE = 2;

    private final PlaybackStream stream;
    private final AudioFormat format;
    private float[] samples = new float[0];

    PipelineAudioStream(PlaybackStream stream) {
        this.stream = stream;
        int channels = stream.format().channels();
        this.format = new AudioFormat(stream.format().sampleRate(), 8 * BYTES_PER_SAMPLE, channels, true, false);
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    /** Reads up to {@code size} bytes of whole frames. An empty buffer means the track is over. */
    @Override
    public ByteBuffer read(int size) throws IOException {
        int channels = format.getChannels();
        int wanted = Math.max(size / BYTES_PER_SAMPLE / channels, 1) * channels;
        if (samples.length < wanted) {
            samples = new float[wanted];
        }
        int count = Math.max(stream.read(samples, 0, wanted), 0);
        ByteBuffer buffer = BufferUtils.createByteBuffer(count * BYTES_PER_SAMPLE);
        for (int i = 0; i < count; i++) {
            buffer.putShort(toShort(samples[i]));
        }
        return buffer.flip();
    }

    @Override
    public void close() {
        stream.close();
    }

    /** Converts a sample exactly as the game converts the samples of its own Ogg files. */
    static short toShort(float sample) {
        return (short) Math.clamp((int) (sample * 32767.5f - 0.5f), Short.MIN_VALUE, Short.MAX_VALUE);
    }
}
