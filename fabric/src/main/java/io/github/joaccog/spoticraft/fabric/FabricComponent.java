package io.github.joaccog.spoticraft.fabric;

import dagger.Component;
import io.github.joaccog.spoticraft.common.AudioModule;
import io.github.joaccog.spoticraft.common.CatalogModule;
import io.github.joaccog.spoticraft.common.CollectionsModule;
import io.github.joaccog.spoticraft.common.ContextModule;
import io.github.joaccog.spoticraft.common.EventModule;
import io.github.joaccog.spoticraft.common.SpoticraftComponent;
import io.github.joaccog.spoticraft.common.StorageModule;
import jakarta.inject.Singleton;

/** The dependency graph Spoticraft runs with on Fabric. */
@Singleton
@Component(
        modules = {
            FabricModule.class,
            EventModule.class,
            CatalogModule.class,
            AudioModule.class,
            StorageModule.class,
            CollectionsModule.class,
            ContextModule.class
        })
interface FabricComponent extends SpoticraftComponent {}
