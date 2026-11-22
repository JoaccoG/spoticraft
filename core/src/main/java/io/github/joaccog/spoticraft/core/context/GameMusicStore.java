package io.github.joaccog.spoticraft.core.context;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.Map;

/** Keeps what the listener changed in the music of each place, in the library (ADR-0007). It deals with its own failures. */
public interface GameMusicStore {
    /** What was saved last, or nothing when there is nothing or it cannot be read. */
    Map<Place, PlaceAdjustment> load();

    void save(Map<Place, PlaceAdjustment> adjustments);
}
