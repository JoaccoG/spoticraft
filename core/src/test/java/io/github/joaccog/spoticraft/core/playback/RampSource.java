package io.github.joaccog.spoticraft.core.playback;

import java.io.IOException;
import java.util.OptionalLong;

/** Decoded audio whose sample number {@code i} is {@code i}, handed out in small, uneven reads like a real decoder. */
final class RampSource implements PcmSource {
    private final AudioFormat format;
    private final int total;
    private final int failAt;
    private int next;
    private boolean closed;

    RampSource(AudioFormat format, int total) {
        this(format, total, -1);
    }

    /** A ramp that fails once it reaches sample {@code failAt}. */
    RampSource(AudioFormat format, int total, int failAt) {
        this.format = format;
        this.total = total;
        this.failAt = failAt;
    }

    @Override
    public AudioFormat format() {
        return format;
    }

    @Override
    public OptionalLong length() {
        return OptionalLong.of(total / format.channels());
    }

    @Override
    public int read(float[] samples, int offset, int length) throws IOException {
        if (next == failAt) {
            throw new IOException("Corrupt frame at " + failAt);
        }
        if (next == total) {
            return -1;
        }
        int count = Math.min(Math.min(length, 1000 * format.channels()), total - next);
        if (failAt >= 0) {
            count = Math.min(count, failAt - next);
        }
        for (int i = 0; i < count; i++) {
            samples[offset + i] = next++;
        }
        return count;
    }

    @Override
    public void close() {
        closed = true;
    }

    boolean closed() {
        return closed;
    }
}
