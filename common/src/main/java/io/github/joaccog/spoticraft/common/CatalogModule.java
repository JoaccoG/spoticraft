package io.github.joaccog.spoticraft.common;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoSet;
import io.github.joaccog.spoticraft.api.source.TrackSource;

/** The sources the catalog gathers tracks from. Every platform's component includes this module. */
@Module
public interface CatalogModule {
    @Binds
    @IntoSet
    TrackSource vanilla(VanillaTrackSource source);
}
