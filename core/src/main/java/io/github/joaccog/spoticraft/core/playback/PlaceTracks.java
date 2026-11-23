package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.List;

/** The tracks that play for a place of the game, as the listener set them. */
@FunctionalInterface
public interface PlaceTracks {
    /** The IDs of the tracks that play in a place, each once. */
    List<String> tracks(Place place);
}
