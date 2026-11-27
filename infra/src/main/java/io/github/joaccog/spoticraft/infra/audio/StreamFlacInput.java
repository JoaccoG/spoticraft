package io.github.joaccog.spoticraft.infra.audio;

import io.nayuki.flac.decode.AbstractFlacLowLevelInput;
import java.io.IOException;
import java.io.InputStream;

/**
 * Feeds the FLAC decoder from a stream that only moves forward. It moves to a later byte by skipping the bytes in
 * between, which a file stream does without reading them.
 */
final class StreamFlacInput extends AbstractFlacLowLevelInput {
    private final InputStream content;
    /** How many bytes the stream has given or skipped so far. */
    private long taken;

    StreamFlacInput(InputStream content) {
        this.content = content;
    }

    /** The furthest byte read so far. Only bytes from there on can be reached. */
    long taken() {
        return taken;
    }

    /** The length of a stream is unknown. */
    @Override
    public long getLength() {
        return -1;
    }

    @Override
    public void seekTo(long position) throws IOException {
        if (position < taken) {
            throw new IOException("A FLAC stream cannot go back to byte " + position);
        }
        content.skipNBytes(position - taken);
        taken = position;
        positionChanged(position);
    }

    @Override
    protected int readUnderlying(byte[] buffer, int offset, int length) throws IOException {
        int read = content.read(buffer, offset, length);
        if (read > 0) {
            taken += read;
        }
        return read;
    }

    @Override
    public void close() throws IOException {
        super.close();
        content.close();
    }
}
