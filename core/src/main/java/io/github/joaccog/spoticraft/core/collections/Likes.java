package io.github.joaccog.spoticraft.core.collections;

import io.github.joaccog.spoticraft.api.event.EventBus;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.ArrayList;
import java.util.List;

/**
 * The tracks the listener likes, to find them again. A track is liked once, and a new like goes first. The listener
 * can put them in any order. Every change is saved at once and announced with {@link LikesChanged}. Safe to use from
 * any thread.
 */
@Singleton
public final class Likes {
    private final TrackListStore store;
    private final EventBus events;

    /** The IDs of the liked tracks, in the listener's order. */
    private final List<String> liked = new ArrayList<>();

    @Inject
    public Likes(@Liked TrackListStore store, EventBus events) {
        this.store = store;
        this.events = events;
    }

    /** Takes back the saved likes and announces them. Call it once. */
    public void start() {
        List<String> saved = store.load();
        synchronized (this) {
            saved.stream().distinct().forEach(liked::add);
            announce();
        }
    }

    /** The IDs of the liked tracks, in the listener's order. */
    public synchronized List<String> liked() {
        return List.copyOf(liked);
    }

    public synchronized boolean likes(String trackId) {
        return liked.contains(trackId);
    }

    /**
     * Likes a track, first of all.
     *
     * @return false when the track was liked already
     */
    public synchronized boolean like(String trackId) {
        if (liked.contains(trackId)) {
            return false;
        }
        liked.addFirst(trackId);
        changed();
        return true;
    }

    /**
     * Takes a track's like back.
     *
     * @return false when the track was not liked
     */
    public synchronized boolean unlike(String trackId) {
        if (!liked.remove(trackId)) {
            return false;
        }
        changed();
        return true;
    }

    /**
     * Moves a liked track to another place, shifting the ones in between.
     *
     * @param from where the track is, from 0
     * @param to where it goes, as a place in the list once it is out of the way
     * @return false when that track is no longer there or the place is past the end
     */
    public synchronized boolean move(int from, int to, String trackId) {
        if (from < 0 || from >= liked.size() || !liked.get(from).equals(trackId) || to < 0 || to >= liked.size()) {
            return false;
        }
        liked.add(to, liked.remove(from));
        changed();
        return true;
    }

    private void changed() {
        store.save(List.copyOf(liked));
        announce();
    }

    private void announce() {
        events.publish(new LikesChanged(List.copyOf(liked)));
    }
}
