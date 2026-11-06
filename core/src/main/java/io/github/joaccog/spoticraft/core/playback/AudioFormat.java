package io.github.joaccog.spoticraft.core.playback;

import java.time.Duration;

/**
 * The shape of decoded audio. Samples are floats from -1 to 1, interleaved by channel: a stereo frame is one left
 * sample followed by one right sample.
 *
 * @param sampleRate frames per second, such as 44100
 * @param channels samples per frame: 1 for mono, 2 for stereo
 */
public record AudioFormat(int sampleRate, int channels) {
    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    public AudioFormat {
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("The sample rate must be positive, found " + sampleRate);
        }
        if (channels <= 0) {
            throw new IllegalArgumentException("There must be at least one channel, found " + channels);
        }
    }

    /** How many whole frames fit in {@code duration}. */
    public long frames(Duration duration) {
        return Math.multiplyExact(duration.toNanos(), sampleRate) / NANOS_PER_SECOND;
    }

    /** How long {@code frames} frames last, rounded up to the nanosecond so {@link #frames} gives them back. */
    public Duration duration(long frames) {
        return Duration.ofNanos(Math.ceilDiv(Math.multiplyExact(frames, NANOS_PER_SECOND), sampleRate));
    }
}
