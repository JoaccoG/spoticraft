package io.github.joaccog.spoticraft.core.collections;

import java.util.List;

/**
 * How the listener lists their playlists.
 *
 * @param sort the sort they chose
 * @param custom the IDs of the playlists in the order they set by hand, kept while another sort shows
 */
public record PlaylistOrder(PlaylistSort sort, List<String> custom) {
    /** The newest first, with no order set by hand. */
    public static final PlaylistOrder DEFAULT = new PlaylistOrder(PlaylistSort.RECENT, List.of());

    public PlaylistOrder {
        custom = List.copyOf(custom);
    }
}
