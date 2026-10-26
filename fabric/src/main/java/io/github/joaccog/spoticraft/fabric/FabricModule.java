package io.github.joaccog.spoticraft.fabric;

import dagger.Binds;
import dagger.Module;
import io.github.joaccog.spoticraft.common.Platform;

/** Fabric implementations of the platform ports. */
@Module
interface FabricModule {
    @Binds
    Platform platform(FabricPlatform platform);
}
