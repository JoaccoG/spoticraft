package io.github.joaccog.spoticraft.core.playback;

import java.time.Duration;

/**
 * The player holds a track paused without having played it, such as the track the last session left. Resuming plays
 * it from its position.
 *
 * @param position where the track waits
 */
public record PlaybackCued(String trackId, Duration position) implements PlaybackEvent {}
