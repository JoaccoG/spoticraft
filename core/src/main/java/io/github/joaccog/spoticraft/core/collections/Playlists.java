package io.github.joaccog.spoticraft.core.collections;

import io.github.joaccog.spoticraft.api.event.EventBus;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.text.Collator;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The listener's playlists, listed the newest first, by name or in an order the listener sets by hand. Every change
 * is saved at once and announced with {@link PlaylistsChanged}. Safe to use from any thread.
 */
@Singleton
public final class Playlists {
    private final PlaylistStore store;
    private final EventBus events;
    private final InstantSource clock;
    private final Supplier<String> ids;

    /** Every playlist by its ID. */
    private final Map<String, Playlist> playlists = new HashMap<>();

    private PlaylistOrder order = PlaylistOrder.DEFAULT;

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
        PlaylistOrder savedOrder = store.loadOrder();
        synchronized (this) {
            saved.forEach(playlist -> playlists.put(playlist.id(), playlist));
            order = savedOrder;
            announce();
        }
    }

    /** Every playlist, in the order they list. */
    public synchronized List<Playlist> shown() {
        return switch (order.sort()) {
            case RECENT -> newestFirst();
            case NAME -> {
                Collator collator = Collator.getInstance(Locale.ROOT);
                collator.setStrength(Collator.SECONDARY);
                yield newestFirst().stream()
                        .sorted(Comparator.comparing(Playlist::name, collator))
                        .toList();
            }
            case CUSTOM -> custom().stream().map(playlists::get).toList();
        };
    }

    /** How the playlists are sorted. */
    public synchronized PlaylistSort sort() {
        return order.sort();
    }

    /**
     * Lists the playlists another way. Sorting them by hand starts from the order they had by hand before, or the
     * first time from the order they show in now.
     */
    public synchronized void sort(PlaylistSort sort) {
        if (sort == order.sort()) {
            return;
        }
        List<String> custom =
                order.custom().isEmpty() ? shown().stream().map(Playlist::id).toList() : order.custom();
        order = new PlaylistOrder(sort, custom);
        store.saveOrder(order);
        announce();
    }

    /**
     * Moves a playlist to another place while they are sorted by hand, shifting the ones in between.
     *
     * @param from where the playlist shows, from 0
     * @param to where it goes, as a place in the list once it is out of the way
     * @return false when they are sorted another way, that playlist no longer shows there or the place is past the end
     */
    public synchronized boolean reorder(int from, int to, String id) {
        List<String> custom = new ArrayList<>(custom());
        if (order.sort() != PlaylistSort.CUSTOM
                || from < 0
                || from >= custom.size()
                || !custom.get(from).equals(id)
                || to < 0
                || to >= custom.size()) {
            return false;
        }
        custom.add(to, custom.remove(from));
        order = new PlaylistOrder(order.sort(), custom);
        store.saveOrder(order);
        announce();
        return true;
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
        playlists.put(made.id(), made);
        store.save(made);
        // A new playlist goes on top of the order set by hand too.
        List<String> custom = new ArrayList<>(custom());
        custom.remove(made.id());
        custom.addFirst(made.id());
        order = new PlaylistOrder(order.sort(), custom);
        store.saveOrder(order);
        announce();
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
        order = new PlaylistOrder(order.sort(), custom());
        store.saveOrder(order);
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

    /**
     * The IDs of every playlist in the order set by hand. Playlists that order does not name, such as a file the
     * listener copied into the library, go first, the newest first.
     */
    private List<String> custom() {
        List<String> custom = new ArrayList<>();
        newestFirst().stream()
                .map(Playlist::id)
                .filter(id -> !order.custom().contains(id))
                .forEach(custom::add);
        order.custom().stream().filter(playlists::containsKey).forEach(custom::add);
        return custom;
    }

    private List<Playlist> newestFirst() {
        return playlists.values().stream()
                .sorted(Comparator.comparing(Playlist::created).reversed().thenComparing(Playlist::id))
                .toList();
    }

    private void put(Playlist playlist) {
        playlists.put(playlist.id(), playlist);
        store.save(playlist);
        announce();
    }

    private void announce() {
        events.publish(new PlaylistsChanged(shown(), order.sort()));
    }
}
