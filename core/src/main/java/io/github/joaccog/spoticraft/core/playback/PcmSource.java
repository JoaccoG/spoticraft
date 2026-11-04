package io.github.joaccog.spoticraft.core.playback;

import java.io.Closeable;
import java.io.IOException;
import java.util.OptionalLong;

/** Decoded audio, read in order from the start. A decoder returns one for each track it opens. */
public interface PcmSource extends Closeable {
    /** Frames {@link #skip} decodes at once when a source has no faster way. */
    int SKIP_FRAMES = 4096;

    AudioFormat format();

    /**
     * Reads the next samples, interleaved by channel.
     *
     * @param samples where to put them
     * @param offset the first position of {@code samples} to fill
     * @param length how many samples to read at most, a whole number of frames
     * @return how many samples it read, a whole number of frames, or -1 when the audio is over
     */
    int read(float[] samples, int offset, int length) throws IOException;

    /** How many frames the whole audio lasts, when the source knows it without decoding it all. */
    default OptionalLong length() {
        return OptionalLong.empty();
    }

    /**
     * Moves ahead without handing over the samples in between, so the next read starts {@code frames} later. It stops
     * at the end of the audio. A source that can jump straight there overrides it, and by default it decodes the
     * samples and drops them.
     */
    default void skip(long frames) throws IOException {
        int channels = format().channels();
        float[] dropped = new float[SKIP_FRAMES * channels];
        long left = frames;
        while (left > 0) {
            int read = read(dropped, 0, (int) Math.min(left, SKIP_FRAMES) * channels);
            if (read < 0) {
                return;
            }
            left -= read / channels;
        }
    }
}
