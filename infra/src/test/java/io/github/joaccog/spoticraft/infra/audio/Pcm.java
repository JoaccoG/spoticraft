package io.github.joaccog.spoticraft.infra.audio;

import io.github.joaccog.spoticraft.core.playback.PcmSource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Objects;

/** What the decoder tests share: their audio files and a few measures of decoded samples. */
final class Pcm {
    private Pcm() {}

    /** A file of {@code src/test/resources/audio}. */
    static InputStream fixture(String name) {
        return Objects.requireNonNull(Pcm.class.getResourceAsStream("/audio/" + name), name);
    }

    /** Every sample left in a source, read {@code readSize} samples at a time. */
    static float[] readAll(PcmSource source, int readSize) throws IOException {
        float[] all = new float[1 << 18];
        int total = 0;
        int read;
        while ((read = source.read(all, total, Math.min(readSize, all.length - total))) > 0) {
            total += read;
        }
        return Arrays.copyOf(all, total);
    }

    /** Estimates the frequency of one channel by counting the times it rises through zero. */
    static double frequency(float[] samples, int channels, int channel, int sampleRate) {
        int frames = samples.length / channels;
        int rises = 0;
        for (int frame = 1; frame < frames; frame++) {
            float before = samples[(frame - 1) * channels + channel];
            float now = samples[frame * channels + channel];
            if (before < 0 && now >= 0) {
                rises++;
            }
        }
        return rises * (double) sampleRate / frames;
    }

    static float peak(float[] samples) {
        float peak = 0;
        for (float sample : samples) {
            peak = Math.max(peak, Math.abs(sample));
        }
        return peak;
    }
}
