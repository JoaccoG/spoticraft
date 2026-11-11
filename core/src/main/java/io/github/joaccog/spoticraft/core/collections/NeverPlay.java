package io.github.joaccog.spoticraft.core.collections;

import io.github.joaccog.spoticraft.api.event.EventBus;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.ArrayList;
import java.util.List;

/**
 * The tracks the listener never wants to hear, the latest first. Every change is saved at once and announced with
 * {@link NeverPlayChanged}. Safe to use from any thread.
 */
@Singleton
public final class NeverPlay {
    private final TrackListStore store;
    private final EventBus events;

    /** The IDs of the blocked tracks, the latest first. */
    private final List<String> blocked = new ArrayList<>();

    @Inject
    public NeverPlay(@NeverPlayed TrackListStore store, EventBus events) {
        this.store = store;
        this.events = events;
    }

    /** Takes back the saved list and announces it. Call it once. */
    public void start() {
        List<String> saved = store.load();
        synchronized (this) {
            saved.stream().distinct().forEach(blocked::add);
            announce();
        }
    }

    /** The IDs of the blocked tracks, the latest first. */
    public synchronized List<String> blocked() {
        return List.copyOf(blocked);
    }

    public synchronized boolean blocks(String trackId) {
        return blocked.contains(trackId);
    }

    /**
     * Adds a track to the list, so it never plays.
     *
     * @return false when the list had it already
     */
    public synchronized boolean block(String trackId) {
        if (blocked.contains(trackId)) {
            return false;
        }
        blocked.addFirst(trackId);
        changed();
        return true;
    }

    /**
     * Lets a track play again.
     *
     * @return false when the list did not have it
     */
    public synchronized boolean allow(String trackId) {
        if (!blocked.remove(trackId)) {
            return false;
        }
        changed();
        return true;
    }

    private void changed() {
        store.save(List.copyOf(blocked));
        announce();
    }

    private void announce() {
        events.publish(new NeverPlayChanged(List.copyOf(blocked)));
    }
}
