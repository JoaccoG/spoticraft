package io.github.joaccog.spoticraft.core.playback;

import java.time.Duration;

/** The listener moved the track to another position in it. */
public record PlaybackSeeked(String trackId, Duration position) implements TransportEvent {}
