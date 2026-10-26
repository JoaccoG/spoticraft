package io.github.joaccog.spoticraft.neoforge;

import dagger.Component;
import io.github.joaccog.spoticraft.common.SpoticraftComponent;
import jakarta.inject.Singleton;

/** The dependency graph Spoticraft runs with on NeoForge. */
@Singleton
@Component(modules = NeoForgeModule.class)
interface NeoForgeComponent extends SpoticraftComponent {}
