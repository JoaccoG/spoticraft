package io.github.joaccog.spoticraft.api.event;

/**
 * Something that happened in Spoticraft. Events are immutable records grouped in sealed hierarchies, one per
 * bounded context, so subscribers can switch over them exhaustively.
 */
public interface Event {}
