package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.core.catalog.Place;

/**
 * A track Spoticraft chose for the situation in the game, because the listener chose nothing.
 *
 * @param place the place whose music it is
 */
public record AutoTrack(String trackId, Place place) {}
