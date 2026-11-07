package io.github.joaccog.spoticraft.core.playback;

/**
 * The tracks the player plays next changed: the listener queued, moved or took out a track, chose another list or
 * changed how it goes through it, or a track ended and the next one started.
 *
 * @param upNext what plays next now
 */
public record UpNextChanged(UpNext upNext) implements QueueEvent {}
