package io.github.joaccog.spoticraft.core.playback;

import jakarta.inject.Inject;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Every {@link AudioStage}, in order. Each track runs through all of them before it reaches the sound engine. */
public final class DspChain {
    private final List<AudioStage> stages;

    @Inject
    public DspChain(Set<AudioStage> stages) {
        this.stages = stages.stream()
                .sorted(Comparator.comparingInt(AudioStage::order))
                .toList();
    }

    /** Starts every stage for one track and chains their processors. */
    public AudioStage.Processor start(AudioFormat format) {
        List<AudioStage.Processor> processors =
                stages.stream().map(stage -> stage.start(format)).toList();
        return (samples, count) -> {
            for (AudioStage.Processor processor : processors) {
                processor.process(samples, count);
            }
        };
    }
}
