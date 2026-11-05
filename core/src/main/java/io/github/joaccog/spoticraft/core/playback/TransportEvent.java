package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.Event;
import java.time.Duration;

/**
 * What the listener does to the track the player holds without changing it: pausing and resuming it. The track keeps
 * its place, so these come between its {@link PlaybackStarted} and the event that ends it.
 */
public sealed interface TransportEvent extends Event permits PlaybackPaused, PlaybackResumed {
    /** The ID of the track it happened to. */
    String trackId();

    /** Where the track stands right after it. */
    Duration position();
}
