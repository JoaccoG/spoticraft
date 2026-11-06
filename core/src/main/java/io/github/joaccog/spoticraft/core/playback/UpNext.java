package io.github.joaccog.spoticraft.core.playback;

import java.util.List;

/**
 * What the player plays after the current track, in order: first the tracks the listener queued, then the tracks of
 * the list still to come.
 *
 * @param queued the IDs of the queued tracks, in the order they play
 * @param listed the IDs of the list's tracks still to come, in the order they play
 */
public record UpNext(List<String> queued, List<String> listed) {
    /** Nothing queued and no list. */
    public static final UpNext EMPTY = new UpNext(List.of(), List.of());

    public UpNext {
        queued = List.copyOf(queued);
        listed = List.copyOf(listed);
    }
}
