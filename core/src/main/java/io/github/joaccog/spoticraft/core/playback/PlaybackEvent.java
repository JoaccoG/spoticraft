package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.Event;

/** What happens to the track the player plays. */
public sealed interface PlaybackEvent extends Event
        permits PlaybackStarted, PlaybackCued, PlaybackEnded, PlaybackFailed {
    /** The ID of the track it happened to. */
    String trackId();
}
