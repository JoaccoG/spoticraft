package io.github.joaccog.spoticraft.core.collections;

import io.github.joaccog.spoticraft.api.event.EventBus;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.time.InstantSource;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The listener's playlists. Every change is saved at once and announced with {@link PlaylistsChanged}. Safe to use
 * from any thread.
 */
@Singleton
public final class Playlists {
    private final PlaylistStore store;
    private final EventBus events;
    private final InstantSource clock;
    private final Supplier<String> ids;

    /** Every playlist by its ID. */
    private final Map<String, Playlist> playlists = new HashMap<>();

    @Inject
    public Playlists(PlaylistStore store, EventBus events, InstantSource clock) {
        this(store, events, clock, () -> UUID.randomUUID().toString());
    }

    /**
     * @param ids makes the ID of each new playlist
     */
    Playlists(PlaylistStore store, EventBus events, InstantSource clock, Supplier<String> ids) {
        this.store = store;
        this.events = events;
        this.clock = clock;
        this.ids = ids;
    }

    /** Takes back the saved playlists and announces them. Call it once. */
    public void start() {
        List<Playlist> saved = store.load();
        synchronized (this) {
            saved.forEach(playlist -> playlists.put(playlist.id(), playlist));
            announce();
        }
    }

    /** Every playlist, the newest first. */
    public synchronized List<Playlist> shown() {
        return playlists.values().stream()
                .sorted(Comparator.comparing(Playlist::created).reversed())
                .toList();
    }

    public synchronized Optional<Playlist> playlist(String id) {
        return Optional.ofNullable(playlists.get(id));
    }

    /**
     * Makes an empty playlist.
     *
     * @throws IllegalArgumentException when the name is blank or too long
     */
    public synchronized Playlist create(String name) {
        Playlist made = new Playlist(ids.get(), name, clock.instant(), List.of());
        put(made);
        return made;
    }

    /**
     * Gives a playlist another name.
     *
     * @return false when there is no such playlist
     * @throws IllegalArgumentException when the name is blank or too long
     */
    public synchronized boolean rename(String id, String name) {
        Playlist playlist = playlists.get(id);
        if (playlist == null) {
            return false;
        }
        put(playlist.renamed(name));
        return true;
    }

    /**
     * Deletes a playlist for good.
     *
     * @return false when there is no such playlist
     */
    public synchronized boolean delete(String id) {
        if (playlists.remove(id) == null) {
            return false;
        }
        store.delete(id);
        announce();
        return true;
    }

    /**
     * Adds a track after a playlist's last, even when the playlist has it already.
     *
     * @return false when there is no such playlist
     */
    public synchronized boolean add(String id, String trackId) {
        Playlist playlist = playlists.get(id);
        if (playlist == null) {
            return false;
        }
        put(playlist.plus(trackId));
        return true;
    }

    /**
     * Takes a track out of a playlist. The listener sees the playlist as it was a moment ago, so the track must still be
     * at the place they saw it.
     *
     * @param place where in the playlist the track is, from 0
     * @return false when there is no such playlist or that track is no longer there
     */
    public synchronized boolean remove(String id, int place, String trackId) {
        Playlist playlist = playlists.get(id);
        if (playlist == null || !playlist.has(place, trackId)) {
            return false;
        }
        put(playlist.minus(place));
        return true;
    }

    /**
     * Moves a playlist's track to another place, shifting the tracks in between.
     *
     * @param from where the track is, from 0
     * @param to where it goes, as a place in the playlist once it is out of the way
     * @return false when there is no such playlist, that track is no longer there or the place is past the end
     */
    public synchronized boolean move(String id, int from, int to, String trackId) {
        Playlist playlist = playlists.get(id);
        if (playlist == null
                || !playlist.has(from, trackId)
                || to < 0
                || to >= playlist.tracks().size()) {
            return false;
        }
        put(playlist.moved(from, to));
        return true;
    }

    private void put(Playlist playlist) {
        playlists.put(playlist.id(), playlist);
        store.save(playlist);
        announce();
    }

    private void announce() {
        events.publish(new PlaylistsChanged(shown(), PlaylistSort.RECENT));
    }
}
