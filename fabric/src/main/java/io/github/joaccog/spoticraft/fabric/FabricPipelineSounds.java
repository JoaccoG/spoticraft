package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.PipelineSound;
import io.github.joaccog.spoticraft.common.PipelineSounds;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import jakarta.inject.Inject;

final class FabricPipelineSounds implements PipelineSounds {
    @Inject
    FabricPipelineSounds() {}

    @Override
    public PipelineSound create(PlaybackStream stream) {
        return new FabricPipelineSound(stream);
    }
}
