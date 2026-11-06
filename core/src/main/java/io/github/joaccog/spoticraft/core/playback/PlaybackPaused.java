package io.github.joaccog.spoticraft.core.playback;

import java.time.Duration;

/** The listener paused the track, which stays where it stopped until it resumes. */
public record PlaybackPaused(String trackId, Duration position) implements TransportEvent {}
