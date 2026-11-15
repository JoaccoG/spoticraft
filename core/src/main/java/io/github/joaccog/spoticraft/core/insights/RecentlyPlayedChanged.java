package io.github.joaccog.spoticraft.core.insights;

import java.util.List;

/**
 * A track started playing, so it is now the most recent.
 *
 * @param tracks the tracks played lately, each once, the latest first
 */
public record RecentlyPlayedChanged(List<RecentTrack> tracks) implements InsightEvent {
    public RecentlyPlayedChanged {
        tracks = List.copyOf(tracks);
    }
}
