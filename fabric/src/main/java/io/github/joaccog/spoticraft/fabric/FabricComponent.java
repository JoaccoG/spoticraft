package io.github.joaccog.spoticraft.fabric;

import dagger.Component;
import io.github.joaccog.spoticraft.common.SpoticraftComponent;
import jakarta.inject.Singleton;

/** The dependency graph Spoticraft runs with on Fabric. */
@Singleton
@Component(modules = FabricModule.class)
interface FabricComponent extends SpoticraftComponent {}
