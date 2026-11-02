package io.github.joaccog.spoticraft.core.playback;

/**
 * One step of the DSP chain, such as volume normalization or the equalizer (ADR-0006). Stages run in ascending
 * {@link #order()} on Spoticraft's audio thread. Each track gets its own {@link Processor} from every stage, so a stage
 * can keep state per track, such as the memory of a filter.
 */
public interface AudioStage {
    /** Where the stage runs in the chain. Lower values run first. */
    int order();

    /** Starts processing one track, before its first samples. */
    Processor start(AudioFormat format);

    /** Processes the samples of one track, in order. */
    @FunctionalInterface
    interface Processor {
        /**
         * Changes the next samples in place.
         *
         * @param samples interleaved samples
         * @param count how many samples of {@code samples} hold audio, from the start
         */
        void process(float[] samples, int count);
    }
}
