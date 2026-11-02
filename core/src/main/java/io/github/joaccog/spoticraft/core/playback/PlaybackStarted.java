package io.github.joaccog.spoticraft.core.playback;

/**
 * A track started playing.
 *
 * @param title the title the library shows for it
 */
public record PlaybackStarted(String trackId, String title) implements PlaybackEvent {}
