package io.github.joaccog.spoticraft.core.insights;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.playback.PlaybackStarted;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;

/**
 * The tracks played lately, each once, the latest first. A track counts from the moment it starts, however long it
 * plays, so the one playing is first. Every change is announced with {@link RecentlyPlayedChanged}. Safe to use from
 * any thread.
 */
@Singleton
public final class RecentlyPlayed {
    /** How many tracks it keeps. */
    public static final int LIMIT = 50;

    private final ListeningHistory history;
    private final EventBus events;
    private final InstantSource clock;
    private final List<RecentTrack> tracks = new ArrayList<>();

    @Inject
    public RecentlyPlayed(ListeningHistory history, EventBus events, InstantSource clock) {
        this.history = history;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Starts following the player and takes back the tracks the history has. Call it once.
     *
     * @throws IOException when the history cannot be read, in which case the list starts from what plays from now on
     */
    public void start() throws IOException {
        events.subscribe(PlaybackStarted.class, this::started);
        events.subscribe(HistoryCleared.class, cleared -> cleared());
        List<RecentTrack> saved = history.recentTracks(LIMIT);
        synchronized (this) {
            // A track that started meanwhile is newer than anything the history has.
            for (RecentTrack track : saved) {
                if (tracks.size() < LIMIT
                        && tracks.stream().noneMatch(kept -> kept.trackId().equals(track.trackId()))) {
                    tracks.add(track);
                }
            }
            announce();
        }
    }

    /** The tracks played lately, each once, the latest first. */
    public synchronized List<RecentTrack> tracks() {
        return List.copyOf(tracks);
    }

    private synchronized void started(PlaybackStarted started) {
        tracks.removeIf(track -> track.trackId().equals(started.trackId()));
        tracks.addFirst(new RecentTrack(started.trackId(), clock.instant()));
        if (tracks.size() > LIMIT) {
            tracks.removeLast();
        }
        announce();
    }

    private synchronized void cleared() {
        tracks.clear();
        announce();
    }

    private void announce() {
        events.publish(new RecentlyPlayedChanged(List.copyOf(tracks)));
    }
}
