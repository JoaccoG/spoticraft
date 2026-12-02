package io.github.joaccog.spoticraft.core.playback;

import java.time.Duration;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Where the listener left off: the track the player held, where it stood, the list it went through and the tracks
 * still queued. The next game takes it back so the listener can carry on.
 *
 * @param position where the track stood
 * @param order the list the player went through and where in it, or null when it went through none
 * @param queued the IDs of the tracks queued, in the order they play
 * @param fromQueue whether the track came from the queued tracks rather than from the list
 */
public record Session(
        String trackId, Duration position, @Nullable PlayOrder order, List<String> queued, boolean fromQueue) {
    public Session {
        queued = List.copyOf(queued);
    }
}
