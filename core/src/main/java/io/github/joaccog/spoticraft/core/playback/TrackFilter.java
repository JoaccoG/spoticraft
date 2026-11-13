package io.github.joaccog.spoticraft.core.playback;

/** Tells which tracks the listener lets the player go to. The others are skipped wherever they come up. */
@FunctionalInterface
public interface TrackFilter {
    /** Lets every track play. */
    TrackFilter ALL = trackId -> true;

    boolean allows(String trackId);
}
