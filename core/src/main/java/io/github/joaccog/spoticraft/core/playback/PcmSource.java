package io.github.joaccog.spoticraft.core.playback;

import java.io.Closeable;
import java.io.IOException;

/** Decoded audio, read in order from the start. A decoder returns one for each track it opens. */
public interface PcmSource extends Closeable {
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
}
