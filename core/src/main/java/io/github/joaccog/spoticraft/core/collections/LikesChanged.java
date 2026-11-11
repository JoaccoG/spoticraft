package io.github.joaccog.spoticraft.core.collections;

import java.util.List;

/**
 * The listener liked a track, took a like back or moved one.
 *
 * @param liked the IDs of the liked tracks, in the listener's order
 */
public record LikesChanged(List<String> liked) implements CollectionEvent {
    public LikesChanged {
        liked = List.copyOf(liked);
    }
}
