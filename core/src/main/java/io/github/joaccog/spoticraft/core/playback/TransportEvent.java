package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.Event;
import java.time.Duration;

/**
 * What the listener does to the track the player holds without changing it: pausing, resuming and seeking it. These
 * come between the track's {@link PlaybackStarted} and the event that ends it.
 */
public sealed interface TransportEvent extends Event permits PlaybackPaused, PlaybackResumed, PlaybackSeeked {
    /** The ID of the track it happened to. */
    String trackId();

    /** Where the track stands right after it. */
    Duration position();
}
