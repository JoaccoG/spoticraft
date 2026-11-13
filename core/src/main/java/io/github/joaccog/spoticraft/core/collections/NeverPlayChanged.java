package io.github.joaccog.spoticraft.core.collections;

import java.util.List;

/**
 * The listener added a track to the never-play list or let one play again.
 *
 * @param blocked the IDs of the blocked tracks, the latest first
 */
public record NeverPlayChanged(List<String> blocked) implements CollectionEvent {
    public NeverPlayChanged {
        blocked = List.copyOf(blocked);
    }
}
