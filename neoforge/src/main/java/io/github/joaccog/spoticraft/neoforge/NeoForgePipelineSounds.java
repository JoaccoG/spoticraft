package io.github.joaccog.spoticraft.neoforge;

import io.github.joaccog.spoticraft.common.PipelineSound;
import io.github.joaccog.spoticraft.common.PipelineSounds;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import jakarta.inject.Inject;

final class NeoForgePipelineSounds implements PipelineSounds {
    @Inject
    NeoForgePipelineSounds() {}

    @Override
    public PipelineSound create(PlaybackStream stream) {
        return new NeoForgePipelineSound(stream);
    }
}
