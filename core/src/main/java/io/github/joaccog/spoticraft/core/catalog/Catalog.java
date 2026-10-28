package io.github.joaccog.spoticraft.core.catalog;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Every track Spoticraft knows about, gathered from its sources. Reads are safe from any thread and always see a
 * whole catalog, never one that is half rebuilt.
 */
@Singleton
public final class Catalog {
    private final Set<TrackSource> sources;
    private final EventBus events;
    private volatile SortedMap<String, Track> tracks = Collections.emptySortedMap();

    @Inject
    public Catalog(Set<TrackSource> sources, EventBus events) {
        this.sources = sources;
        this.events = events;
    }

    /**
     * Asks every source for its tracks, replaces the catalog with them and publishes {@link CatalogUpdated}. A track
     * ID belongs to one source: when two sources provide the same ID, the catalog keeps the first source's track.
     */
    public synchronized void refresh() {
        SortedMap<String, Track> found = new TreeMap<>();
        for (TrackSource source : sources) {
            for (SourceTrack track : source.tracks()) {
                found.putIfAbsent(track.id(), new Track(track.id(), FallbackTitle.of(track.id()), source.id()));
            }
        }
        tracks = Collections.unmodifiableSortedMap(found);
        events.publish(new CatalogUpdated(found.size()));
    }

    /** Every track, sorted by ID. */
    public List<Track> tracks() {
        return List.copyOf(tracks.values());
    }

    public Optional<Track> track(String id) {
        return Optional.ofNullable(tracks.get(id));
    }
}
