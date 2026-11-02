package io.github.joaccog.spoticraft.core.playback;

/**
 * The shape of decoded audio. Samples are floats from -1 to 1, interleaved by channel: a stereo frame is one left
 * sample followed by one right sample.
 *
 * @param sampleRate frames per second, such as 44100
 * @param channels samples per frame: 1 for mono, 2 for stereo
 */
public record AudioFormat(int sampleRate, int channels) {
    public AudioFormat {
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("The sample rate must be positive, found " + sampleRate);
        }
        if (channels <= 0) {
            throw new IllegalArgumentException("There must be at least one channel, found " + channels);
        }
    }
}
