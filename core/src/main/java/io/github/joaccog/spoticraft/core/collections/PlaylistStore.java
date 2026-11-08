package io.github.joaccog.spoticraft.core.collections;

import java.util.List;

/** Keeps the listener's playlists and how they list them in the library (ADR-0007). It deals with its own failures. */
public interface PlaylistStore {
    /** Every saved playlist, in no particular order. A playlist that cannot be read is left out. */
    List<Playlist> load();

    /** Saves a new playlist, or the new state of one saved before. */
    void save(Playlist playlist);

    void delete(String id);

    /** The order saved last, or {@link PlaylistOrder#DEFAULT} when there is none or it cannot be read. */
    PlaylistOrder loadOrder();

    void saveOrder(PlaylistOrder order);
}
