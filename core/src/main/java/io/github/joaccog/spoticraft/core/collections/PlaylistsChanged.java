package io.github.joaccog.spoticraft.core.collections;

import java.util.List;

/**
 * The listener's playlists changed: one was made, renamed, edited or deleted, or they are listed another way.
 *
 * @param playlists every playlist, in the order they list
 * @param sort how they are sorted
 */
public record PlaylistsChanged(List<Playlist> playlists, PlaylistSort sort) implements CollectionEvent {
    public PlaylistsChanged {
        playlists = List.copyOf(playlists);
    }
}
