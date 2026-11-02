package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DspChainTest {
    private static final AudioFormat STEREO = new AudioFormat(48000, 2);

    @Test
    void runsTheStagesInOrder() {
        List<String> ran = new ArrayList<>();
        DspChain chain = new DspChain(Set.of(stage(200, "equalizer", ran), stage(100, "normalizer", ran)));

        chain.start(STEREO).process(new float[4], 4);

        assertThat(ran).containsExactly("normalizer", "equalizer");
    }

    @Test
    void givesEveryTrackItsOwnProcessors() {
        AudioStage counter = new AudioStage() {
            @Override
            public int order() {
                return 0;
            }

            @Override
            public Processor start(AudioFormat format) {
                int[] calls = {0};
                return (samples, count) -> samples[0] = ++calls[0];
            }
        };
        DspChain chain = new DspChain(Set.of(counter));
        AudioStage.Processor first = chain.start(STEREO);
        AudioStage.Processor second = chain.start(STEREO);
        float[] samples = new float[2];

        first.process(samples, 2);
        first.process(samples, 2);
        second.process(samples, 2);

        assertThat(samples[0]).isEqualTo(1);
    }

    @Test
    void leavesTheSamplesAloneWithoutStages() {
        float[] samples = {0.25f, -0.5f};

        new DspChain(Set.of()).start(STEREO).process(samples, 2);

        assertThat(samples).containsExactly(0.25f, -0.5f);
    }

    private static AudioStage stage(int order, String name, List<String> ran) {
        return new AudioStage() {
            @Override
            public int order() {
                return order;
            }

            @Override
            public Processor start(AudioFormat format) {
                return (samples, count) -> ran.add(name);
            }
        };
    }
}
