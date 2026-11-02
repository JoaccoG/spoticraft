package io.github.joaccog.spoticraft.neoforge;

import dagger.Binds;
import dagger.Module;
import io.github.joaccog.spoticraft.common.PipelineSounds;
import io.github.joaccog.spoticraft.common.Platform;

/** NeoForge implementations of the platform ports. */
@Module
interface NeoForgeModule {
    @Binds
    Platform platform(NeoForgePlatform platform);

    @Binds
    PipelineSounds pipelineSounds(NeoForgePipelineSounds sounds);
}
