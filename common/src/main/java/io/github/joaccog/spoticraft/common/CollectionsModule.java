package io.github.joaccog.spoticraft.common;

import dagger.Binds;
import dagger.Module;
import io.github.joaccog.spoticraft.core.playback.TrackFilter;

/** What the listener's collections decide for the rest of the mod. Every platform's component includes this module. */
@Module
public interface CollectionsModule {
    @Binds
    TrackFilter trackFilter(NeverPlayFilter filter);
}
