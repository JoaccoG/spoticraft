package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.random.RandomGenerator;

/**
 * Where the listener is in the game, as far as music goes: the place whose music fits, how long to wait between its
 * tracks, and whether it cuts the music already playing, as the game does for the dragon fight and the credits.
 *
 * @param minDelay the shortest silence between tracks, in game ticks
 * @param maxDelay the longest silence between tracks, in game ticks
 * @param replacesMusic whether the game cuts the music playing when this situation begins
 */
public record MusicSituation(Place place, int minDelay, int maxDelay, boolean replacesMusic) {
    public MusicSituation {
        if (minDelay < 0 || maxDelay < minDelay) {
            throw new IllegalArgumentException("No silence from " + minDelay + " to " + maxDelay + " ticks");
        }
    }

    /** A silence between tracks, picked at random from the range. */
    int nextDelay(RandomGenerator random) {
        return minDelay == maxDelay ? minDelay : random.nextInt(minDelay, maxDelay + 1);
    }

    /** The short wait before the music of a situation that cuts in begins. */
    int cutInDelay(RandomGenerator random) {
        return random.nextInt(0, minDelay / 2 + 1);
    }
}
