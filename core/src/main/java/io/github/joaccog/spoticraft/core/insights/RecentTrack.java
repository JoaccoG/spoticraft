package io.github.joaccog.spoticraft.core.insights;

import java.time.Instant;

/**
 * A track the player listened to lately.
 *
 * @param lastPlayed when it last started playing
 */
public record RecentTrack(String trackId, Instant lastPlayed) {}
