package io.github.joaccog.spoticraft.core.playback;

/**
 * A track could not be played, or stopped halfway because its audio could not be read.
 *
 * @param problem what went wrong, for the log
 */
public record PlaybackFailed(String trackId, String problem) implements PlaybackEvent {}
