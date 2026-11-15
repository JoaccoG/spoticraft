package io.github.joaccog.spoticraft.core.insights;

import java.time.Duration;

/**
 * How much the player listened to one track over some time.
 *
 * @param listened how long it played in all, without its pauses
 * @param listens how many times it started
 */
public record TrackListening(String trackId, Duration listened, int listens) {}
