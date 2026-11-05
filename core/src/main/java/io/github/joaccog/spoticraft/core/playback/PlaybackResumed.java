package io.github.joaccog.spoticraft.core.playback;

import java.time.Duration;

/** The paused track plays again from where it stopped. */
public record PlaybackResumed(String trackId, Duration position) implements TransportEvent {}
