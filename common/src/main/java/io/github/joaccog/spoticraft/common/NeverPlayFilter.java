package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.collections.NeverPlay;
import io.github.joaccog.spoticraft.core.playback.TrackFilter;
import jakarta.inject.Inject;

/** Lets the player go to every track except the ones on the never-play list. */
final class NeverPlayFilter implements TrackFilter {
    private final NeverPlay neverPlay;

    @Inject
    NeverPlayFilter(NeverPlay neverPlay) {
        this.neverPlay = neverPlay;
    }

    @Override
    public boolean allows(String trackId) {
        return !neverPlay.blocks(trackId);
    }
}
