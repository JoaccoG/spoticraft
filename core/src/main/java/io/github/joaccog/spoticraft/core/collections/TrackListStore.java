package io.github.joaccog.spoticraft.core.collections;

import java.util.List;

/**
 * Keeps a list of track IDs in the library (ADR-0007), such as the liked tracks or the never-play list. It deals with
 * its own failures.
 */
public interface TrackListStore {
    /** The IDs saved last, in order, or none when there are none or they cannot be read. */
    List<String> load();

    void save(List<String> trackIds);
}
