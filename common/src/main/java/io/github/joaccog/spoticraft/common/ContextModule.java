package io.github.joaccog.spoticraft.common;

import dagger.Binds;
import dagger.Module;
import io.github.joaccog.spoticraft.core.context.GameMusicAdjustments;
import io.github.joaccog.spoticraft.core.playback.PlaceTracks;

/** What the rules of each place decide for the rest of the mod. Every platform's component includes this module. */
@Module
public interface ContextModule {
    @Binds
    PlaceTracks placeTracks(GameMusicAdjustments adjustments);
}
