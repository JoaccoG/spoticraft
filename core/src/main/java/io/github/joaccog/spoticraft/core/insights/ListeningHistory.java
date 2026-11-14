package io.github.joaccog.spoticraft.core.insights;

import java.io.IOException;
import java.util.List;

/** Every listen of the player, kept in the library (ADR-0007). */
public interface ListeningHistory {
    void record(Listen listen) throws IOException;

    /** The latest listens, the most recent first. */
    List<Listen> recent(int limit) throws IOException;

    /** The tracks listened to lately, each once, the one that last started first. */
    List<RecentTrack> recentTracks(int limit) throws IOException;
}
